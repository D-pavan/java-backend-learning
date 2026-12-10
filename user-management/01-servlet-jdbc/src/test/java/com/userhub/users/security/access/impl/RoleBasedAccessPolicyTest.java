package com.userhub.users.security.access.impl;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.model.user.Role;
import com.userhub.users.security.access.AccessPolicy;
import com.userhub.users.security.context.CurrentUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoleBasedAccessPolicyTest {

    private static final CurrentUser ADMIN = new CurrentUser(1, "admin@example.com", Role.ADMIN);
    private static final CurrentUser USER = new CurrentUser(2, "user@example.com", Role.USER);
    private static final long OTHER_USER_ID = 3;
    private static final long OTHER_ADMIN_ID = 4;

    private final AccessPolicy policy = new RoleBasedAccessPolicy();

    @Nested
    @DisplayName("List all users: ADMIN ✅ | USER ❌")
    class ListUsers {
        @Test
        void admin() {
            assertDoesNotThrow(() -> policy.checkCanListUsers(ADMIN));
        }

        @Test
        void user() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanListUsers(USER));
        }
    }

    @Nested
    @DisplayName("View a user: ADMIN any | USER self only")
    class ViewUser {
        @Test
        void adminViewsAnyone() {
            assertDoesNotThrow(() -> policy.checkCanViewUser(ADMIN, ADMIN.id()));
            assertDoesNotThrow(() -> policy.checkCanViewUser(ADMIN, OTHER_USER_ID));
        }

        @Test
        void userViewsOnlySelf() {
            assertDoesNotThrow(() -> policy.checkCanViewUser(USER, USER.id()));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanViewUser(USER, OTHER_USER_ID));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanViewUser(USER, ADMIN.id()));
        }
    }

    @Nested
    @DisplayName("Create a user: ADMIN ✅ | USER ❌")
    class CreateUser {
        @Test
        void admin() {
            assertDoesNotThrow(() -> policy.checkCanCreateUser(ADMIN));
        }

        @Test
        void user() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanCreateUser(USER));
        }
    }

    @Nested
    @DisplayName("PUT / PATCH profile: ADMIN any | USER self only, can't change active")
    class UpdateUser {
        @Test
        void adminUpdatesAnyoneIncludingActive() {
            assertDoesNotThrow(() -> policy.checkCanUpdateUser(ADMIN, OTHER_USER_ID, false));
            assertDoesNotThrow(() -> policy.checkCanUpdateUser(ADMIN, OTHER_USER_ID, true));
            assertDoesNotThrow(() -> policy.checkCanUpdateUser(ADMIN, ADMIN.id(), false));
        }

        @Test
        void userUpdatesOnlySelf() {
            assertDoesNotThrow(() -> policy.checkCanUpdateUser(USER, USER.id(), false));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanUpdateUser(USER, OTHER_USER_ID, false));
        }

        @Test
        void userCannotChangeActiveEvenOnSelf() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanUpdateUser(USER, USER.id(), true));
        }
    }

    @Nested
    @DisplayName("Change role: ADMIN ✅ but not own role | USER ❌ (last-ADMIN rule: UserService)")
    class ChangeRole {
        @Test
        void adminChangesOthersRoles() {
            assertDoesNotThrow(() -> policy.checkCanChangeRole(ADMIN, OTHER_USER_ID));
            assertDoesNotThrow(() -> policy.checkCanChangeRole(ADMIN, OTHER_ADMIN_ID));
        }

        @Test
        void adminCannotChangeOwnRole() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanChangeRole(ADMIN, ADMIN.id()));
        }

        @Test
        void userCannotChangeAnyRole() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanChangeRole(USER, OTHER_USER_ID));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanChangeRole(USER, USER.id()));
        }
    }

    @Nested
    @DisplayName("Change password: ADMIN own only | USER own only")
    class ChangePassword {
        @Test
        void everyoneChangesOwnPassword() {
            assertDoesNotThrow(() -> policy.checkCanChangePassword(ADMIN, ADMIN.id()));
            assertDoesNotThrow(() -> policy.checkCanChangePassword(USER, USER.id()));
        }

        @Test
        void nobodyChangesSomeoneElsesPassword() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanChangePassword(ADMIN, OTHER_USER_ID));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanChangePassword(USER, OTHER_USER_ID));
        }
    }

    @Nested
    @DisplayName("Delete a user: ADMIN ✅ but not self | USER ❌")
    class DeleteUser {
        @Test
        void adminDeletesOthers() {
            assertDoesNotThrow(() -> policy.checkCanDeleteUser(ADMIN, OTHER_USER_ID));
            assertDoesNotThrow(() -> policy.checkCanDeleteUser(ADMIN, OTHER_ADMIN_ID));
        }

        @Test
        void adminCannotDeleteSelf() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanDeleteUser(ADMIN, ADMIN.id()));
        }

        @Test
        void userCannotDelete() {
            assertThrows(AccessDeniedException.class, () -> policy.checkCanDeleteUser(USER, OTHER_USER_ID));
            assertThrows(AccessDeniedException.class, () -> policy.checkCanDeleteUser(USER, USER.id()));
        }
    }
}
