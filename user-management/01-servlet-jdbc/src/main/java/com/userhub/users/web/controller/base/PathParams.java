package com.userhub.users.web.controller.base;

import com.userhub.users.exception.request.RouteNotFoundException;

public record PathParams(Long id, String action) {

    public static PathParams parse(String pathInfo) throws RouteNotFoundException {
        String trimmed = pathInfo == null ? "" : pathInfo.replaceAll("^/+|/+$", "");
        if (trimmed.isEmpty()) {
            return new PathParams(null, null);
        }
        String[] segments = trimmed.split("/");
        if (segments.length > 2) {
            throw new RouteNotFoundException(pathInfo);
        }
        return new PathParams(parseId(segments[0], pathInfo), segments.length == 2 ? segments[1] : null);
    }

    public boolean isRoot() {
        return id == null;
    }

    public boolean isId() {
        return id != null && action == null;
    }

    public boolean isAction(String name) {
        return id != null && name.equals(action);
    }

    private static long parseId(String segment, String pathInfo) throws RouteNotFoundException {
        if (!segment.matches("\\d{1,18}")) {
            throw new RouteNotFoundException(pathInfo);
        }
        long id = Long.parseLong(segment);
        if (id <= 0) {
            throw new RouteNotFoundException(pathInfo);
        }
        return id;
    }
}
