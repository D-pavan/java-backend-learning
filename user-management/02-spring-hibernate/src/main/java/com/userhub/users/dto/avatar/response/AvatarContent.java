package com.userhub.users.dto.avatar.response;

public record AvatarContent(String mediaType, byte[] data) {

    public AvatarContent {
        data = data.clone();
    }

    @Override
    public byte[] data() {
        return data.clone();
    }
}
