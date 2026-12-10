package com.userhub.users.exception.request;

import com.userhub.users.exception.category.NotFoundException;

public class RouteNotFoundException extends NotFoundException {

    public RouteNotFoundException(String path) {
        super("ROUTE_NOT_FOUND", "No endpoint for " + path);
    }
}
