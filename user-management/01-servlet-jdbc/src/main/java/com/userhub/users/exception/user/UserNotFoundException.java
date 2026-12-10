package com.userhub.users.exception.user;

import com.userhub.users.exception.category.NotFoundException;

public class UserNotFoundException extends NotFoundException {

    public UserNotFoundException(long id) {
        super("USER_NOT_FOUND", "No user with id " + id);
    }
}
