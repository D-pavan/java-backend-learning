package com.userhub.users.mapper.user;

import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.dto.user.response.AvatarResponse;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.User;

import java.util.List;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreatedAt(), user.getUpdatedAt(), toAvatarResponse(user));
    }

    private static AvatarResponse toAvatarResponse(User user) {
        AvatarInfo avatar = user.getAvatar();
        if (avatar == null) {
            return null;
        }
        String url = Api.USERS_PATH.substring(1) + "/" + user.getId() + "/avatar?v=" + avatar.uploadedAt().toEpochMilli();
        return new AvatarResponse(url, avatar.type().mediaType(), avatar.sizeBytes(), avatar.uploadedAt());
    }

    public static List<UserResponse> toResponses(List<User> users) {
        return users.stream().map(UserMapper::toResponse).toList();
    }
}
