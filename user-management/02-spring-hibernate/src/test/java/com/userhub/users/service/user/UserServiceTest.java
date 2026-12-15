package com.userhub.users.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.userhub.users.config.properties.AuthProperties;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidCurrentPasswordException;
import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.validation.password.PasswordPolicy;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    private static final CurrentUser ADMIN = actor(99L, Role.ADMIN);

    @Mock
    private UserRepository repository;

    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final AtomicLong ids = new AtomicLong(1);
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, encoder, new PasswordPolicy(new AuthProperties(true, 8)));
        when(repository.saveAndFlush(any())).thenAnswer(call -> {
            User user = call.getArgument(0);
            if (user.getId() == null) {
                ReflectionTestUtils.setField(user, "id", ids.getAndIncrement());
            }
            return user;
        });
    }

    @Test
    void createUserDefaultsToUserRoleNormalizesEmailAndHashesPassword() {
        UserResponse created = service.createUser(new CreateUserRequest(" Ann ", " Ann@Example.COM ", "secret123", null));

        assertThat(created.name()).isEqualTo("Ann");
        assertThat(created.email()).isEqualTo("ann@example.com");
        assertThat(created.role()).isEqualTo(Role.USER);
        verify(repository).saveAndFlush(any());
    }

    @Test
    void passwordIsStoredHashed() {
        service.createUser(new CreateUserRequest("Ann", "ann@example.com", "secret123", Role.ADMIN));

        verify(repository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(user ->
                user.getPasswordHash().startsWith("{bcrypt}") && encoder.matches("secret123", user.getPasswordHash())));
    }

    @Test
    void weakPasswordIsRejectedBeforeSaving() {
        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("Ann", "ann@example.com", "short", null)))
                .isInstanceOf(WeakPasswordException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void duplicateEmailIsRejected() {
        when(repository.existsByEmail("ann@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest("Ann", "ANN@example.com", "secret123", null)))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessage("Email already in use: ann@example.com");
    }

    @Test
    void unknownIdIsNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUser(9)).isInstanceOf(UserNotFoundException.class)
                .hasMessage("No user with id 9");
    }

    @Test
    void patchKeepsFieldsThatWereNotSent() {
        User ann = existing(1L, "Ann", "ann@example.com", Role.USER);

        UserResponse patched = service.patchUser(ADMIN, 1, new PatchUserRequest(null, null, false));

        assertThat(patched.name()).isEqualTo("Ann");
        assertThat(patched.email()).isEqualTo("ann@example.com");
        assertThat(patched.active()).isFalse();
        assertThat(ann.isActive()).isFalse();
    }

    @Test
    void lastActiveAdminCannotBeDeletedDemotedOrDeactivated() {
        User root = existing(1L, "Root", "root@example.com", Role.ADMIN);
        when(repository.findByRoleAndActiveTrueOrderByIdAsc(Role.ADMIN)).thenReturn(List.of(root));

        assertThatThrownBy(() -> service.deleteUser(ADMIN, 1)).isInstanceOf(LastAdminException.class);
        assertThatThrownBy(() -> service.changeRole(ADMIN, 1, Role.USER)).isInstanceOf(LastAdminException.class);
        assertThatThrownBy(() -> service.patchUser(ADMIN, 1, new PatchUserRequest(null, null, false)))
                .isInstanceOf(LastAdminException.class);
    }

    @Test
    void anAdminCanBeDemotedWhenAnotherRemains() {
        User root = existing(1L, "Root", "root@example.com", Role.ADMIN);
        User other = existing(2L, "Other", "other@example.com", Role.ADMIN);
        when(repository.findByRoleAndActiveTrueOrderByIdAsc(Role.ADMIN)).thenReturn(List.of(root, other));

        assertThat(service.changeRole(ADMIN, 1, Role.USER).role()).isEqualTo(Role.USER);
    }

    @Test
    void noLockIsTakenWhenNoAdminIsRemoved() {
        existing(1L, "Root", "root@example.com", Role.ADMIN);

        service.patchUser(ADMIN, 1, new PatchUserRequest("Root Admin", null, null));

        verify(repository, never()).findByRoleAndActiveTrueOrderByIdAsc(any());
    }

    @Test
    void changePasswordChecksTheCurrentOneFirst() {
        User ann = existing(1L, "Ann", "ann@example.com", Role.USER);
        ann.changePasswordHash(encoder.encode("secret123"));

        // wrong current password is reported first
        assertThatThrownBy(() -> service.changePassword(1, new ChangePasswordRequest("wrong", "x")))
                .isInstanceOf(InvalidCurrentPasswordException.class);
        assertThatThrownBy(() -> service.changePassword(1, new ChangePasswordRequest("secret123", "secret123")))
                .isInstanceOf(WeakPasswordException.class)
                .hasMessage("new password must differ from the current one");

        service.changePassword(1, new ChangePasswordRequest("secret123", "better456"));
        assertThat(encoder.matches("better456", ann.getPasswordHash())).isTrue();
    }

    @Test
    void youCannotChangeYourOwnRoleOrDeleteYourself() {
        existing(1L, "Root", "root@example.com", Role.ADMIN);
        CurrentUser root = actor(1L, Role.ADMIN);

        assertThatThrownBy(() -> service.changeRole(root, 1, Role.USER))
                .isInstanceOf(AccessDeniedException.class).hasMessage("You cannot change your own role");
        assertThatThrownBy(() -> service.deleteUser(root, 1))
                .isInstanceOf(AccessDeniedException.class).hasMessage("You cannot delete your own account");
        verify(repository, never()).findById(1L);
    }

    @Test
    void onlyAnAdminChangesActive() {
        User ann = existing(1L, "Ann", "ann@example.com", Role.USER);
        CurrentUser self = actor(1L, Role.USER);

        assertThatThrownBy(() -> service.patchUser(self, 1, new PatchUserRequest(null, null, false)))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only an ADMIN can activate or deactivate an account");
        assertThat(ann.isActive()).isTrue();

        // same value is not a change
        assertThat(service.patchUser(self, 1, new PatchUserRequest("Annie", null, true)).name()).isEqualTo("Annie");
    }

    @Test
    void registerAlwaysCreatesAUser() {
        UserResponse created = service.register(new RegisterRequest("Ann", "ann@example.com", "secret123"));

        assertThat(created.role()).isEqualTo(Role.USER);
    }

    @Test
    void initialAdminOnlyIntoAnEmptyTable() {
        when(repository.count()).thenReturn(0L);
        assertThat(service.createInitialAdmin("Root", "root@example.com", "secret123").role()).isEqualTo(Role.ADMIN);

        when(repository.count()).thenReturn(1L);
        assertThatThrownBy(() -> service.createInitialAdmin("Root", "root2@example.com", "secret123"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static CurrentUser actor(long id, Role role) {
        User user = new User("Actor", "actor" + id + "@example.com", "{noop}x", role);
        ReflectionTestUtils.setField(user, "id", id);
        return CurrentUser.from(user);
    }

    private User existing(long id, String name, String email, Role role) {
        User user = new User(name, email, encoder.encode("secret123"), role);
        ReflectionTestUtils.setField(user, "id", id);
        when(repository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }
}
