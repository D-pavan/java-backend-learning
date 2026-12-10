package com.userhub.users.exception.user;

import com.userhub.users.exception.category.ConflictException;

public class LastAdminException extends ConflictException {

    public LastAdminException() {
        super("LAST_ADMIN", "The last active ADMIN cannot be demoted, deactivated or deleted");
    }
}
