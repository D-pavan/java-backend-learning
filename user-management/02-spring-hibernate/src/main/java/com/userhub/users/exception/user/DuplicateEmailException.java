package com.userhub.users.exception.user;

import com.userhub.users.exception.category.ConflictException;

public class DuplicateEmailException extends ConflictException {

    public DuplicateEmailException(String email) {
        super("EMAIL_TAKEN", "Email already in use: " + email);
    }
}
