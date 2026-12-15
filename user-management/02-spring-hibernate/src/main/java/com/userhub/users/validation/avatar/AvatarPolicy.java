package com.userhub.users.validation.avatar;

import java.util.List;

import org.springframework.stereotype.Component;

import com.userhub.users.config.properties.AvatarProperties;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.model.avatar.ImageType;

/** The image type comes from the magic bytes, never from the Content-Type header. */
@Component
public class AvatarPolicy {

    private final long maxBytes;

    public AvatarPolicy(AvatarProperties properties) {
        this.maxBytes = properties.maxSize().toBytes();
    }

    public ImageType check(byte[] data) {
        if (data == null || data.length == 0) {
            throw new InvalidAvatarException(List.of("image is required"));
        }
        if (data.length > maxBytes) {
            throw new InvalidAvatarException(List.of("image must be at most " + maxBytes / (1024 * 1024) + " MB"));
        }
        return ImageType.detect(data)
                .orElseThrow(() -> new InvalidAvatarException(List.of("image must be PNG, JPEG, GIF or WEBP")));
    }
}
