package com.userhub.users.mapper.user;

import com.userhub.users.dto.user.response.AvatarResponse;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.util.json.JsonUtil;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class UserMapperTest {

    private static final Instant T = Instant.parse("2026-12-10T10:00:00Z");

    private static User ann() {
        return User.builder().id(7L).name("Ann").email("ann@example.com").passwordHash("pbkdf2_sha256$1$secret$hash")
                .role(Role.USER).active(true).createdAt(T).updatedAt(T).build();
    }

    @Test
    void copiesEveryPublicField() {
        assertEquals(new UserResponse(7, "Ann", "ann@example.com", Role.USER, true, T, T, null), UserMapper.toResponse(ann()));
    }

    @Test
    void theJsonNeverContainsTheHash() throws Exception {
        String json = JsonUtil.mapper().writeValueAsString(UserMapper.toResponse(ann()));

        assertFalse(json.contains("secret"), json);
        assertFalse(json.contains("password"), json);
        assertEquals("{\"id\":7,\"name\":\"Ann\",\"email\":\"ann@example.com\",\"role\":\"USER\",\"active\":true,"
                + "\"createdAt\":\"2026-12-10T10:00:00Z\",\"updatedAt\":\"2026-12-10T10:00:00Z\",\"avatar\":null}", json);
    }

    @Test
    void avatarGetsAVersionedUrl() {
        User withPicture = ann().toBuilder().avatar(new AvatarInfo(1, ImageType.PNG, 1234, T)).build();

        assertEquals(new AvatarResponse("api/users/7/avatar?v=" + T.toEpochMilli(), "image/png", 1234, T),
                UserMapper.toResponse(withPicture).avatar());
    }

    @Test
    void mapsListsInOrder() {
        User bob = ann().toBuilder().id(8L).email("bob@example.com").build();

        assertEquals(List.of(7L, 8L), UserMapper.toResponses(List.of(ann(), bob)).stream().map(UserResponse::id).toList());
    }
}
