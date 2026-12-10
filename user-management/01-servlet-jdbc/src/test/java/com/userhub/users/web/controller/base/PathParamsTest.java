package com.userhub.users.web.controller.base;

import com.userhub.users.exception.request.RouteNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathParamsTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "/", "//"})
    void rootForms(String pathInfo) throws Exception {
        assertTrue(PathParams.parse(pathInfo).isRoot());
    }

    @Test
    void idAndAction() throws Exception {
        PathParams id = PathParams.parse("/5");
        PathParams role = PathParams.parse("/5/role/");

        assertTrue(id.isId());
        assertEquals(5L, id.id());
        assertTrue(role.isAction("role"));
        assertFalse(role.isId());
        assertFalse(role.isAction("password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/abc", "/0", "/-1", "/5/role/extra", "/1234567890123456789012", "/5x"})
    void badPathsAreNotFound(String pathInfo) {
        assertThrows(RouteNotFoundException.class, () -> PathParams.parse(pathInfo));
    }
}
