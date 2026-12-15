package com.userhub.users.exception.avatar;

import java.util.List;

import com.userhub.users.exception.category.ValidationException;

public class InvalidAvatarException extends ValidationException {

    public InvalidAvatarException(List<String> errors) {
        super("INVALID_AVATAR", errors);
    }
}
