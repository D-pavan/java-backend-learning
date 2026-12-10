package com.userhub.users.exception.request;

import com.userhub.users.exception.category.PayloadTooLargeException;

public class RequestTooLargeException extends PayloadTooLargeException {

    public RequestTooLargeException(long maxBytes) {
        super("REQUEST_TOO_LARGE", "Request body is larger than " + maxBytes / 1024 + " KB");
    }
}
