package com.userhub.users.dto.auth.response;

import com.userhub.users.dto.user.response.UserResponse;

public record AuthResponse(UserResponse user, String csrfToken) {
}
