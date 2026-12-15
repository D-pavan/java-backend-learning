package com.userhub.users.validation.avatar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.userhub.users.config.properties.AvatarProperties;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.model.avatar.ImageType;

class AvatarPolicyTest {

    private final AvatarPolicy policy = new AvatarPolicy(new AvatarProperties(DataSize.ofMegabytes(1), Duration.ofHours(1)));

    @Test
    void detectsTheTypeFromTheBytes() {
        assertThat(policy.check(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0))).isEqualTo(ImageType.PNG);
        assertThat(policy.check(bytes(0xFF, 0xD8, 0xFF, 0xE0))).isEqualTo(ImageType.JPEG);
        assertThat(policy.check(bytes('G', 'I', 'F', '8', '9', 'a'))).isEqualTo(ImageType.GIF);
        assertThat(policy.check(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'))).isEqualTo(ImageType.WEBP);
    }

    @Test
    void rejectsEmptyUnknownAndTooLarge() {
        assertThatThrownBy(() -> policy.check(new byte[0]))
                .isInstanceOf(InvalidAvatarException.class).hasMessage("image is required");
        assertThatThrownBy(() -> policy.check("hello".getBytes()))
                .isInstanceOf(InvalidAvatarException.class).hasMessage("image must be PNG, JPEG, GIF or WEBP");

        byte[] tooLarge = new byte[1024 * 1024 + 1];
        tooLarge[0] = (byte) 0xFF;
        tooLarge[1] = (byte) 0xD8;
        tooLarge[2] = (byte) 0xFF;
        assertThatThrownBy(() -> policy.check(tooLarge))
                .isInstanceOf(InvalidAvatarException.class).hasMessage("image must be at most 1 MB");
    }

    private static byte[] bytes(int... values) {
        byte[] data = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            data[i] = (byte) values[i];
        }
        return data;
    }
}
