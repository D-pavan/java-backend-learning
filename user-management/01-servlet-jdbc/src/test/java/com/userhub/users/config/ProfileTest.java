package com.userhub.users.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProfileTest {

    @Test
    void parsesCaseInsensitive() {
        assertEquals(Profile.PROD, Profile.from("prod"));
        assertEquals(Profile.PROD, Profile.from(" PROD "));
        assertEquals(Profile.DEV, Profile.from("Dev"));
    }

    @Test
    void defaultsToDevWhenMissing() {
        assertEquals(Profile.DEV, Profile.from(null));
        assertEquals(Profile.DEV, Profile.from("  "));
    }

    @Test
    void rejectsUnknownProfile() {
        assertThrows(IllegalArgumentException.class, () -> Profile.from("prd"));
    }

    @Test
    void idIsLowercase() {
        assertEquals("prod", Profile.PROD.id());
    }
}
