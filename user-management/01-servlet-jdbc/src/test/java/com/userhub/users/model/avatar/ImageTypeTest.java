package com.userhub.users.model.avatar;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImageTypeTest {

    private static byte[] bytes(int... values) {
        byte[] data = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            data[i] = (byte) values[i];
        }
        return data;
    }

    @Test
    void detectsEachFormatByItsMagicBytes() {
        assertEquals(Optional.of(ImageType.PNG), ImageType.detect(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0)));
        assertEquals(Optional.of(ImageType.JPEG), ImageType.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0)));
        assertEquals(Optional.of(ImageType.GIF), ImageType.detect("GIF89a...".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.of(ImageType.WEBP), ImageType.detect("RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void refusesEverythingElse() {
        assertEquals(Optional.empty(), ImageType.detect("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8)));
        assertEquals(Optional.empty(), ImageType.detect("RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.empty(), ImageType.detect(bytes(0x89, 'P')));
        assertEquals(Optional.empty(), ImageType.detect(new byte[0]));
    }
}
