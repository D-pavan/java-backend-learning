package com.userhub.users.web.request;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestPaths {

    private RequestPaths() {
    }

    public static String pathOf(HttpServletRequest req) {
        return req.getRequestURI().substring(req.getContextPath().length());
    }
}
