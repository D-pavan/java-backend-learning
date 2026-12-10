package com.userhub.users.validation.avatar;

import com.userhub.users.constants.AppConstants.Avatar;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.model.avatar.ImageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AvatarValidatorTest {

    private final AvatarValidator validator = new AvatarValidator();

    @Test
    void returnsTheDetectedType() throws Exception {
        assertEquals(ImageType.JPEG, validator.validate(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}));
    }

    @Test
    void emptyTooBigAndUnknownAreRejected() {
        byte[] tooBig = new byte[Avatar.MAX_BYTES + 1];
        tooBig[0] = (byte) 0xFF;
        tooBig[1] = (byte) 0xD8;
        tooBig[2] = (byte) 0xFF;

        assertEquals("image is required",
                assertThrows(InvalidAvatarException.class, () -> validator.validate(new byte[0])).getMessage());
        assertEquals("image must be at most 2 MB",
                assertThrows(InvalidAvatarException.class, () -> validator.validate(tooBig)).getMessage());
        assertEquals("image must be PNG, JPEG, GIF or WEBP",
                assertThrows(InvalidAvatarException.class, () -> validator.validate("hello".getBytes())).getMessage());
    }
}
