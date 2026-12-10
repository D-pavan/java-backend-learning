package com.userhub.users.security.access;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.security.context.CurrentUser;

public interface AccessPolicy {

    void checkCanListUsers(CurrentUser actor) throws AccessDeniedException;

    void checkCanViewUser(CurrentUser actor, long targetId) throws AccessDeniedException;

    void checkCanCreateUser(CurrentUser actor) throws AccessDeniedException;

    void checkCanUpdateUser(CurrentUser actor, long targetId, boolean changesActive) throws AccessDeniedException;

    void checkCanChangeRole(CurrentUser actor, long targetId) throws AccessDeniedException;

    void checkCanChangePassword(CurrentUser actor, long targetId) throws AccessDeniedException;

    void checkCanDeleteUser(CurrentUser actor, long targetId) throws AccessDeniedException;
}
