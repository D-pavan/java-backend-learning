package com.userhub.users.exception.avatar;

import com.userhub.users.exception.category.NotFoundException;

public class AvatarNotFoundException extends NotFoundException {

    public AvatarNotFoundException(long userId) {
        super("AVATAR_NOT_FOUND", "User " + userId + " has no profile picture");
    }
}
