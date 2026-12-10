package com.userhub.users.model.avatar;

import java.util.Arrays;
import java.util.Optional;

public enum ImageType {

    PNG("image/png") {
        @Override
        boolean matches(byte[] d) {
            return startsWith(d, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
        }
    },
    JPEG("image/jpeg") {
        @Override
        boolean matches(byte[] d) {
            return startsWith(d, 0, 0xFF, 0xD8, 0xFF);
        }
    },
    GIF("image/gif") {
        @Override
        boolean matches(byte[] d) {
            return startsWith(d, 0, 'G', 'I', 'F', '8', '7', 'a') || startsWith(d, 0, 'G', 'I', 'F', '8', '9', 'a');
        }
    },
    WEBP("image/webp") {
        @Override
        boolean matches(byte[] d) {
            return startsWith(d, 0, 'R', 'I', 'F', 'F') && startsWith(d, 8, 'W', 'E', 'B', 'P');
        }
    };

    private final String mediaType;

    ImageType(String mediaType) {
        this.mediaType = mediaType;
    }

    public String mediaType() {
        return mediaType;
    }

    abstract boolean matches(byte[] data);

    public static Optional<ImageType> detect(byte[] data) {
        return Arrays.stream(values()).filter(type -> type.matches(data)).findFirst();
    }

    private static boolean startsWith(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
