package com.userhub.users.web.error;

import java.time.Instant;
import java.util.List;

public record ApiError(int status, String code, String message, List<String> errors, String path, Instant timestamp) {
}
