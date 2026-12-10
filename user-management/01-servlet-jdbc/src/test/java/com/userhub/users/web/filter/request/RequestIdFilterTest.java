package com.userhub.users.web.filter.request;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class RequestIdFilterTest {

    @Test
    void keepsASafeClientId() {
        assertEquals("abc-123_XYZ", RequestIdFilter.requestIdFrom("abc-123_XYZ"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"has space", "line\nbreak", "semi;colon"})
    void replacesMissingOrUnsafeIdsWithAUuid(String header) {
        String id = RequestIdFilter.requestIdFrom(header);

        assertNotEquals(header, id);
        assertDoesNotThrow(() -> UUID.fromString(id));
    }

    @Test
    void rejectsOverlongIds() {
        assertNotEquals("a".repeat(65), RequestIdFilter.requestIdFrom("a".repeat(65)));
        assertEquals("a".repeat(64), RequestIdFilter.requestIdFrom("a".repeat(64)));
    }
}
