package com.userhub.users.repository.factory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RepositoryTypeTest {

    @Test
    void parsesCaseInsensitively() {
        assertEquals(RepositoryType.JDBC, RepositoryType.from(" JDBC "));
        assertEquals(RepositoryType.MEMORY, RepositoryType.from("memory"));
    }

    @Test
    void unknownTypeNamesTheAllowedOnes() {
        assertEquals("Unknown repository.type 'mongo'. Allowed: [jdbc, memory]",
                assertThrows(IllegalArgumentException.class, () -> RepositoryType.from("mongo")).getMessage());
    }
}
