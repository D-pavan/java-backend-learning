package com.userhub.users.service.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import com.userhub.users.aop.logging.LogEvent;
import com.userhub.users.config.properties.AuthProperties;
import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.auth.RegistrationDisabledException;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.service.user.UserService;

/** Login, registration and the current user. */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final AuthProperties authProperties;

    public AuthService(AuthenticationManager authenticationManager, UserService userService,
                       AuthProperties authProperties) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.authProperties = authProperties;
    }

    // Unknown email, wrong password and inactive account all give the same error.
    @LogEvent(value = "Login succeeded for #{#result.principal.username} (id #{#result.principal.id})",
            onError = "Login failed for #{#request.email}: #{#exception.cause?.class?.simpleName ?: 'email or password missing'}")
    public Authentication login(LoginRequest request) {
        if (isBlank(request.email()) || request.password() == null || request.password().isEmpty()) {
            throw new InvalidCredentialsException();
        }
        try {
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        } catch (AuthenticationException e) {
            InvalidCredentialsException invalid = new InvalidCredentialsException();
            invalid.initCause(e);                     // the real reason, for the log line only (never sent)
            throw invalid;
        }
    }

    public UserResponse register(RegisterRequest request) {
        if (!authProperties.selfRegistration()) {
            throw new RegistrationDisabledException();
        }
        return userService.register(request);
    }

    public UserResponse me(CurrentUser user) {
        if (user == null) {
            throw new NotAuthenticatedException();
        }
        return userService.findActiveUser(user.getId()).orElseThrow(NotAuthenticatedException::new);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
