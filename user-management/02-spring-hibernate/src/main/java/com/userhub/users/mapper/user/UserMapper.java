package com.userhub.users.mapper.user;

import java.util.List;

import com.userhub.users.dto.user.response.AvatarResponse;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.model.avatar.Avatar;
import com.userhub.users.model.user.User;

/** Call inside a transaction: the avatar is lazy. */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreatedAt(), user.getUpdatedAt(), toAvatarResponse(user));
    }

    public static List<UserResponse> toResponses(List<User> users) {
        return users.stream().map(UserMapper::toResponse).toList();
    }

    private static AvatarResponse toAvatarResponse(User user) {
        Avatar avatar = user.getAvatar();
        if (avatar == null) {
            return null;
        }
        // ?v= changes on every upload so the browser does not show a cached picture.
        String url = "api/users/" + user.getId() + "/avatar?v=" + avatar.getUploadedAt().toEpochMilli();
        return new AvatarResponse(url, avatar.getType().mediaType(), avatar.getSizeBytes(), avatar.getUploadedAt());
    }
}
