package com.userhub.users.exception.request;

import com.userhub.users.exception.category.ValidationException;

import java.util.List;

public class MalformedRequestException extends ValidationException {

    public MalformedRequestException(String error) {
        super("MALFORMED_REQUEST", List.of(error));
    }
}
