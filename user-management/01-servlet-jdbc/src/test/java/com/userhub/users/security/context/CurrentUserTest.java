package com.userhub.users.security.context;

import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrentUserTest {

    private static User.Builder ann() {
        return User.builder().name("Ann").email("ann@example.com").passwordHash("secret-hash").role(Role.ADMIN);
    }

    @Test
    void takesOnlyIdEmailAndRoleFromTheUser() {
        CurrentUser current = CurrentUser.from(ann().id(7L).build());

        assertEquals(new CurrentUser(7, "ann@example.com", Role.ADMIN), current);
        assertFalse(current.toString().contains("secret-hash"));
        assertTrue(current.isAdmin());
        assertTrue(current.isSelf(7));
        assertFalse(current.isSelf(8));
    }

    @Test
    void unsavedUserCannotBeCurrent() {
        assertThrows(IllegalArgumentException.class, () -> CurrentUser.from(ann().build()));
    }

    @Test
    void survivesSerialization() throws Exception {
        CurrentUser original = new CurrentUser(7, "ann@example.com", Role.USER);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(original);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertEquals(original, in.readObject());
        }
    }
}
