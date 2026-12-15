package com.userhub.users.exception.auth;

import com.userhub.users.exception.category.ForbiddenException;

public class RegistrationDisabledException extends ForbiddenException {

    public RegistrationDisabledException() {
        super("REGISTRATION_DISABLED", "Self-registration is disabled");
    }
}
