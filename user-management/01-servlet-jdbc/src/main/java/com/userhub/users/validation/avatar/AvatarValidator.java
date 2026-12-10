package com.userhub.users.validation.avatar;

import com.userhub.users.constants.AppConstants.Avatar;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.model.avatar.ImageType;

import java.util.List;
import java.util.Optional;

public class AvatarValidator {

    public ImageType validate(byte[] data) throws InvalidAvatarException {
        if (data == null || data.length == 0) {
            throw new InvalidAvatarException(List.of("image is required"));
        }
        if (data.length > Avatar.MAX_BYTES) {
            throw new InvalidAvatarException(List.of("image must be at most " + Avatar.MAX_BYTES / (1024 * 1024) + " MB"));
        }
        Optional<ImageType> type = ImageType.detect(data);
        return type.orElseThrow(() -> new InvalidAvatarException(List.of("image must be PNG, JPEG, GIF or WEBP")));
    }
}
