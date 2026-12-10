package com.userhub.users.model.avatar;

import java.util.Objects;

public final class AvatarImage {

    private final ImageType type;
    private final byte[] data;

    public AvatarImage(ImageType type, byte[] data) {
        this.type = Objects.requireNonNull(type, "type");
        this.data = Objects.requireNonNull(data, "data").clone();
    }

    public ImageType type() {
        return type;
    }

    public byte[] data() {
        return data.clone();
    }

    public int size() {
        return data.length;
    }

    @Override
    public String toString() {
        return "AvatarImage{" + type + ", " + data.length + " bytes}";
    }
}
