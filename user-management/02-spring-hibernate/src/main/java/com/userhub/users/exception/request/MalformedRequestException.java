package com.userhub.users.exception.request;

import java.util.List;

import com.userhub.users.exception.category.ValidationException;

public class MalformedRequestException extends ValidationException {

    public MalformedRequestException(String error) {
        super("MALFORMED_REQUEST", List.of(error));
    }
}
