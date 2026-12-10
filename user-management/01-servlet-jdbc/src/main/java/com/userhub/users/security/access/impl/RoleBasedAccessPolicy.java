package com.userhub.users.security.access.impl;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.security.access.AccessPolicy;
import com.userhub.users.security.context.CurrentUser;

public class RoleBasedAccessPolicy implements AccessPolicy {

    @Override
    public void checkCanListUsers(CurrentUser actor) throws AccessDeniedException {
        requireAdmin(actor, "Only an ADMIN can list users");
    }

    @Override
    public void checkCanViewUser(CurrentUser actor, long targetId) throws AccessDeniedException {
        requireSelfOrAdmin(actor, targetId, "You can only view your own account");
    }

    @Override
    public void checkCanCreateUser(CurrentUser actor) throws AccessDeniedException {
        requireAdmin(actor, "Only an ADMIN can create users");
    }

    @Override
    public void checkCanUpdateUser(CurrentUser actor, long targetId, boolean changesActive) throws AccessDeniedException {
        requireSelfOrAdmin(actor, targetId, "You can only update your own account");
        if (changesActive && !actor.isAdmin()) {
            throw new AccessDeniedException("Only an ADMIN can activate or deactivate an account");
        }
    }

    @Override
    public void checkCanChangeRole(CurrentUser actor, long targetId) throws AccessDeniedException {
        requireAdmin(actor, "Only an ADMIN can change roles");
        if (actor.isSelf(targetId)) {
            throw new AccessDeniedException("You cannot change your own role");
        }
    }

    @Override
    public void checkCanChangePassword(CurrentUser actor, long targetId) throws AccessDeniedException {
        if (!actor.isSelf(targetId)) {
            throw new AccessDeniedException("You can only change your own password");
        }
    }

    @Override
    public void checkCanDeleteUser(CurrentUser actor, long targetId) throws AccessDeniedException {
        requireAdmin(actor, "Only an ADMIN can delete users");
        if (actor.isSelf(targetId)) {
            throw new AccessDeniedException("You cannot delete your own account");
        }
    }

    private static void requireAdmin(CurrentUser actor, String message) throws AccessDeniedException {
        if (!actor.isAdmin()) {
            throw new AccessDeniedException(message);
        }
    }

    private static void requireSelfOrAdmin(CurrentUser actor, long targetId, String message) throws AccessDeniedException {
        if (!actor.isAdmin() && !actor.isSelf(targetId)) {
            throw new AccessDeniedException(message);
        }
    }
}
