package com.userhub.users.exception.avatar;

import com.userhub.users.exception.category.ValidationException;

import java.util.List;

public class InvalidAvatarException extends ValidationException {

    public InvalidAvatarException(List<String> errors) {
        super("INVALID_AVATAR", errors);
    }
}
