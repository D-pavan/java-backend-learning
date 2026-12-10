package com.userhub.users.model.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    private static User.Builder ann() {
        return User.builder().name("Ann").email("ann@example.com").passwordHash("secret-hash").role(Role.USER);
    }

    @Test
    void builderSetsFieldsAndDefaultsActiveToTrue() {
        User user = ann().build();

        assertEquals("Ann", user.getName());
        assertEquals(Role.USER, user.getRole());
        assertTrue(user.isActive());
        assertEquals(null, user.getId());
    }

    @Test
    void requiredFieldsAreChecked() {
        assertThrows(IllegalArgumentException.class, () -> ann().name(" ").build());
        assertThrows(IllegalArgumentException.class, () -> ann().email(null).build());
        assertThrows(IllegalArgumentException.class, () -> ann().passwordHash("").build());
        assertThrows(NullPointerException.class, () -> ann().role(null).build());
    }

    @Test
    void toBuilderCopiesWithoutChangingTheOriginal() {
        User original = ann().id(1L).build();

        User changed = original.toBuilder().name("Annie").active(false).build();

        assertEquals("Ann", original.getName());
        assertTrue(original.isActive());
        assertEquals("Annie", changed.getName());
        assertFalse(changed.isActive());
        assertEquals(original, changed);
    }

    @Test
    void equalityIsById() {
        assertNotEquals(ann().id(1L).build(), ann().id(2L).build());
        assertNotEquals(ann().build(), ann().build());
    }

    @Test
    void toStringNeverContainsThePasswordHash() {
        assertFalse(ann().build().toString().contains("secret-hash"));
    }
}
