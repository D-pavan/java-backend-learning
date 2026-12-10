package com.userhub.users.service.user.impl;

import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.avatar.AvatarNotFoundException;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidCurrentPasswordException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.impl.InMemoryAvatarRepository;
import com.userhub.users.repository.user.impl.InMemoryUserRepository;
import com.userhub.users.security.access.impl.RoleBasedAccessPolicy;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.password.impl.Pbkdf2PasswordHasher;
import com.userhub.users.service.user.UserService;
import com.userhub.users.service.user.query.UserFilter;
import com.userhub.users.support.user.UserServiceFixture;
import com.userhub.users.validation.avatar.AvatarValidator;
import com.userhub.users.validation.password.PasswordPolicyValidator;
import com.userhub.users.validation.user.UserValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;

import static com.userhub.users.support.user.UserServiceFixture.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceImplTest {

    private UserServiceFixture fixture;
    private UserService service;
    private CurrentUser admin;
    private CurrentUser ann;

    @BeforeEach
    void setUp() throws Exception {
        fixture = UserServiceFixture.create();
        service = fixture.service;
        admin = fixture.seedAdmin();
        ann = fixture.createUser(admin, "ann@example.com", Role.USER);
    }

    @Nested
    class InitialAdminAndRegister {
        @Test
        void initialAdminIsValidatedNormalizedAndHashed() throws Exception {
            UserService fresh = UserServiceFixture.create().service;

            User created = fresh.createInitialAdmin("  Boss ", " Admin@Example.COM ", PASSWORD);

            assertEquals(Role.ADMIN, created.getRole());
            assertEquals("Boss", created.getName());
            assertEquals("admin@example.com", created.getEmail());
            assertFalse(created.getPasswordHash().contains(PASSWORD));
        }

        @Test
        void initialAdminOnlyIntoAnEmptyStore() {
            assertThrows(IllegalStateException.class, () -> service.createInitialAdmin("X", "x@example.com", PASSWORD));
        }

        @Test
        void registerCreatesAnActiveUser() throws Exception {
            User bob = service.register(new RegisterRequest("Bob", "Bob@Example.com", PASSWORD));

            assertEquals(Role.USER, bob.getRole());
            assertTrue(bob.isActive());
            assertEquals("bob@example.com", bob.getEmail());
        }

        @Test
        void registerValidatesAndRejectsDuplicates() {
            assertThrows(InvalidUserException.class, () -> service.register(new RegisterRequest("", "bad", PASSWORD)));
            assertThrows(WeakPasswordException.class, () -> service.register(new RegisterRequest("Bob", "bob@example.com", "short")));
            assertThrows(DuplicateEmailException.class, () -> service.register(new RegisterRequest("Ann", "ANN@example.com", PASSWORD)));
        }
    }

    @Nested
    class VerifyCredentials {
        @Test
        void rightPasswordFindsTheUserCaseInsensitiveEmail() {
            assertEquals(ann.id(), service.verifyCredentials(" ANN@example.com", PASSWORD).orElseThrow().getId());
        }

        @Test
        void wrongPasswordUnknownEmailAndBlanksAllGiveEmpty() {
            assertTrue(service.verifyCredentials("ann@example.com", "wrong-pass-1").isEmpty());
            assertTrue(service.verifyCredentials("nobody@example.com", PASSWORD).isEmpty());
            assertTrue(service.verifyCredentials("", PASSWORD).isEmpty());
            assertTrue(service.verifyCredentials("ann@example.com", null).isEmpty());
        }

        @Test
        void weakerHashIsUpgradedOnLogin() throws Exception {
            InMemoryUserRepository store = new InMemoryUserRepository(Clock.systemUTC());
            UserService oldRelease = serviceWith(store, UserServiceFixture.FAST_ITERATIONS);
            UserService newRelease = serviceWith(store, UserServiceFixture.FAST_ITERATIONS * 2);
            oldRelease.createInitialAdmin("Admin", "admin@example.com", PASSWORD);

            String upgraded = newRelease.verifyCredentials("admin@example.com", PASSWORD).orElseThrow().getPasswordHash();

            assertTrue(upgraded.contains("$" + UserServiceFixture.FAST_ITERATIONS * 2 + "$"), upgraded);
            assertTrue(newRelease.verifyCredentials("admin@example.com", PASSWORD).isPresent());
        }

        private UserService serviceWith(InMemoryUserRepository store, int iterations) {
            return new UserServiceImpl(store, new InMemoryAvatarRepository(), new Pbkdf2PasswordHasher(iterations),
                    new UserValidator(), new PasswordPolicyValidator(8), new AvatarValidator(), new RoleBasedAccessPolicy(),
                    Clock.systemUTC());
        }
    }

    @Nested
    class ListAndGet {
        @Test
        void adminListsWithFilters() throws Exception {
            fixture.createUser(admin, "boss2@example.com", Role.ADMIN);

            assertEquals(3, service.listUsers(admin, UserFilter.none()).size());
            assertEquals(List.of("admin@example.com", "boss2@example.com"),
                    service.listUsers(admin, new UserFilter(Role.ADMIN, null)).stream().map(User::getEmail).toList());
            assertEquals(3, service.listUsers(admin, null).size());
        }

        @Test
        void userCannotList() {
            assertThrows(AccessDeniedException.class, () -> service.listUsers(ann, UserFilter.none()));
        }

        @Test
        void getRespectsAccessAndExistence() throws Exception {
            assertEquals("ann@example.com", service.getUser(ann, ann.id()).getEmail());
            assertThrows(AccessDeniedException.class, () -> service.getUser(ann, admin.id()));
            assertThrows(UserNotFoundException.class, () -> service.getUser(admin, 999));
        }

        @Test
        void userProbingMissingIdsGets403Not404() {
            assertThrows(AccessDeniedException.class, () -> service.getUser(ann, 999));
        }
    }

    @Nested
    class Create {
        @Test
        void adminCreatesAnyRoleDefaultUser() throws Exception {
            User noRole = service.createUser(admin, new CreateUserRequest("Carl", "carl@example.com", PASSWORD, null));
            User boss = service.createUser(admin, new CreateUserRequest("Dana", "dana@example.com", PASSWORD, Role.ADMIN));

            assertEquals(Role.USER, noRole.getRole());
            assertEquals(Role.ADMIN, boss.getRole());
        }

        @Test
        void userCannotCreate() {
            assertThrows(AccessDeniedException.class,
                    () -> service.createUser(ann, new CreateUserRequest("Carl", "carl@example.com", PASSWORD, Role.USER)));
        }
    }

    @Nested
    class ReplaceAndPatch {
        @Test
        void putReplacesAllEditableFields() throws Exception {
            User updated = service.replaceUser(ann, ann.id(), new UpdateUserRequest("Ann Lee", "Ann.Lee@example.com", true));

            assertEquals("Ann Lee", updated.getName());
            assertEquals("ann.lee@example.com", updated.getEmail());
        }

        @Test
        void putNeedsEveryField() {
            assertThrows(InvalidUserException.class, () -> service.replaceUser(ann, ann.id(), new UpdateUserRequest("Ann", "ann@example.com", null)));
            assertThrows(InvalidUserException.class, () -> service.replaceUser(ann, ann.id(), new UpdateUserRequest(null, "ann@example.com", true)));
        }

        @Test
        void patchChangesOnlySentFields() throws Exception {
            User patched = service.patchUser(ann, ann.id(), new PatchUserRequest("Annie", null, null));

            assertEquals("Annie", patched.getName());
            assertEquals("ann@example.com", patched.getEmail());
            assertTrue(patched.isActive());
        }

        @Test
        void emptyPatchAndInvalidMergedResultAreRejected() {
            assertThrows(InvalidUserException.class, () -> service.patchUser(ann, ann.id(), new PatchUserRequest(null, null, null)));
            assertThrows(InvalidUserException.class, () -> service.patchUser(ann, ann.id(), new PatchUserRequest(null, "not-an-email", null)));
        }

        @Test
        void emailClashIsAConflict() {
            assertThrows(DuplicateEmailException.class, () -> service.patchUser(ann, ann.id(), new PatchUserRequest(null, "Admin@example.com", null)));
        }

        @Test
        void userCannotChangeActiveOrEditOthers() {
            assertThrows(AccessDeniedException.class, () -> service.patchUser(ann, ann.id(), new PatchUserRequest(null, null, false)));
            assertThrows(AccessDeniedException.class, () -> service.patchUser(ann, admin.id(), new PatchUserRequest("X", null, null)));
        }

        @Test
        void sendingTheCurrentActiveValueIsNotAChange() throws Exception {
            service.replaceUser(ann, ann.id(), new UpdateUserRequest("Ann", "ann@example.com", true));
        }

        @Test
        void adminDeactivatesAUserWhoIsThenLoggedOut() throws Exception {
            service.patchUser(admin, ann.id(), new PatchUserRequest(null, null, false));

            assertThrows(NotAuthenticatedException.class, () -> service.getUser(ann, ann.id()));
        }
    }

    @Nested
    class Roles {
        @Test
        void adminPromotesAndDemotesOthers() throws Exception {
            assertEquals(Role.ADMIN, service.changeRole(admin, ann.id(), Role.ADMIN).getRole());
            assertEquals(Role.USER, service.changeRole(admin, ann.id(), Role.USER).getRole());
        }

        @Test
        void roleIsRequiredAndOwnRoleIsOffLimits() {
            assertThrows(InvalidUserException.class, () -> service.changeRole(admin, ann.id(), null));
            assertThrows(AccessDeniedException.class, () -> service.changeRole(admin, admin.id(), Role.USER));
            assertThrows(AccessDeniedException.class, () -> service.changeRole(ann, ann.id(), Role.ADMIN));
        }

        @Test
        void staleSessionUsesTheCurrentRole() throws Exception {
            CurrentUser annAsAdmin = CurrentUser.from(service.changeRole(admin, ann.id(), Role.ADMIN));
            service.changeRole(admin, ann.id(), Role.USER);

            assertThrows(AccessDeniedException.class, () -> service.listUsers(annAsAdmin, UserFilter.none()));
        }
    }

    @Nested
    class LastAdmin {
        private CurrentUser second;

        @BeforeEach
        void secondAdmin() throws Exception {
            second = fixture.createUser(admin, "second@example.com", Role.ADMIN);
        }

        @Test
        void canDemoteDeactivateOrDeleteWhileAnotherActiveAdminRemains() throws Exception {
            service.changeRole(admin, second.id(), Role.USER);
            service.changeRole(admin, second.id(), Role.ADMIN);
            service.patchUser(admin, second.id(), new PatchUserRequest(null, null, false));
            service.deleteUser(admin, second.id());
        }

        @Test
        void lastActiveAdminCannotBeRemovedAnyWay() throws Exception {
            service.patchUser(admin, second.id(), new PatchUserRequest(null, null, false));

            CurrentUser third = fixture.createUser(admin, "third@example.com", Role.ADMIN);
            service.deleteUser(admin, third.id());
            assertThrows(LastAdminException.class, () -> service.patchUser(admin, admin.id(), new PatchUserRequest(null, null, false)));
        }

        @Test
        void deletingOrDemotingTheOtherOfTwoAdminsLeavesOne() throws Exception {
            service.deleteUser(second, admin.id());

            assertThrows(LastAdminException.class, () -> service.patchUser(second, second.id(), new PatchUserRequest(null, null, false)));
        }
    }

    @Nested
    class Passwords {
        @Test
        void ownPasswordChangesWithTheRightCurrentPassword() throws Exception {
            service.changePassword(ann, ann.id(), new ChangePasswordRequest(PASSWORD, "brand-new-pass-1"));

            assertTrue(service.verifyCredentials("ann@example.com", "brand-new-pass-1").isPresent());
            assertTrue(service.verifyCredentials("ann@example.com", PASSWORD).isEmpty());
        }

        @Test
        void wrongCurrentWeakOrSamePasswordFails() {
            assertThrows(InvalidCurrentPasswordException.class,
                    () -> service.changePassword(ann, ann.id(), new ChangePasswordRequest("wrong-pass-1", "brand-new-pass-1")));
            assertThrows(WeakPasswordException.class,
                    () -> service.changePassword(ann, ann.id(), new ChangePasswordRequest(PASSWORD, "short")));
            assertThrows(WeakPasswordException.class,
                    () -> service.changePassword(ann, ann.id(), new ChangePasswordRequest(PASSWORD, PASSWORD)));
        }

        @Test
        void evenAnAdminCannotChangeSomeoneElsesPassword() {
            assertThrows(AccessDeniedException.class,
                    () -> service.changePassword(admin, ann.id(), new ChangePasswordRequest(PASSWORD, "brand-new-pass-1")));
        }
    }

    @Nested
    class Delete {
        @Test
        void adminDeletesOthersAndTheirSessionStopsWorking() throws Exception {
            service.deleteUser(admin, ann.id());

            assertThrows(UserNotFoundException.class, () -> service.getUser(admin, ann.id()));
            assertThrows(NotAuthenticatedException.class, () -> service.getUser(ann, ann.id()));
        }

        @Test
        void cannotDeleteSelfMissingOrAsUser() {
            assertThrows(AccessDeniedException.class, () -> service.deleteUser(admin, admin.id()));
            assertThrows(UserNotFoundException.class, () -> service.deleteUser(admin, 999));
            assertThrows(AccessDeniedException.class, () -> service.deleteUser(ann, admin.id()));
        }
    }

    @Test
    void missingActorIsNotAuthenticated() {
        assertThrows(NotAuthenticatedException.class, () -> service.listUsers(null, UserFilter.none()));
    }

    @Nested
    class Avatars {

        private final byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

        @Test
        void selfUploadsReadsAndDeletes() throws Exception {
            User updated = service.uploadAvatar(ann, ann.id(), png);

            assertEquals(ImageType.PNG, updated.getAvatar().type());
            assertEquals(png.length, updated.getAvatar().sizeBytes());
            assertArrayEquals(png, service.getAvatar(ann, ann.id()).data());

            service.deleteAvatar(ann, ann.id());
            assertFalse(service.getUser(ann, ann.id()).hasAvatar());
            assertTrue(fixture.avatars.findById(updated.getAvatar().id()).isEmpty());
            assertThrows(AvatarNotFoundException.class, () -> service.getAvatar(ann, ann.id()));
        }

        @Test
        void adminMayManageAnyonesPictureButUserOnlyTheirOwn() throws Exception {
            service.uploadAvatar(admin, ann.id(), png);
            assertTrue(service.getAvatar(admin, ann.id()).size() > 0);

            assertThrows(AccessDeniedException.class, () -> service.uploadAvatar(ann, admin.id(), png));
            assertThrows(AccessDeniedException.class, () -> service.getAvatar(ann, admin.id()));
            assertThrows(AccessDeniedException.class, () -> service.deleteAvatar(ann, admin.id()));
        }

        @Test
        void rejectsNonImages() {
            byte[] html = "<html><script>alert(1)</script></html>".getBytes(java.nio.charset.StandardCharsets.UTF_8);

            assertThrows(InvalidAvatarException.class, () -> service.uploadAvatar(ann, ann.id(), html));
            assertThrows(InvalidAvatarException.class, () -> service.uploadAvatar(ann, ann.id(), new byte[0]));
        }

        @Test
        void aNewUploadReplacesAndDeletesTheOldPicture() throws Exception {
            long oldId = service.uploadAvatar(ann, ann.id(), png).getAvatar().id();

            long newId = service.uploadAvatar(ann, ann.id(), png).getAvatar().id();

            assertNotEquals(oldId, newId);
            assertTrue(fixture.avatars.findById(oldId).isEmpty());
            assertTrue(fixture.avatars.findById(newId).isPresent());
        }

        @Test
        void deletingTheUserDeletesThePicture() throws Exception {
            long avatarId = service.uploadAvatar(ann, ann.id(), png).getAvatar().id();

            service.deleteUser(admin, ann.id());

            assertTrue(fixture.avatars.findById(avatarId).isEmpty());
        }

        @Test
        void missingPictureAndMissingUserAreDifferent404s() {
            assertThrows(AvatarNotFoundException.class, () -> service.getAvatar(ann, ann.id()));
            assertThrows(AvatarNotFoundException.class, () -> service.deleteAvatar(ann, ann.id()));
            assertThrows(UserNotFoundException.class, () -> service.getAvatar(admin, 999));
        }
    }
}
