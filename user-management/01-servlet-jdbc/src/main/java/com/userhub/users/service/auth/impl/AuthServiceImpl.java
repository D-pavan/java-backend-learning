package com.userhub.users.service.auth.impl;

import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.auth.RegistrationDisabledException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.user.User;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.service.auth.AuthService;
import com.userhub.users.service.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserService userService;
    private final boolean registrationEnabled;

    public AuthServiceImpl(UserService userService, boolean registrationEnabled) {
        this.userService = userService;
        this.registrationEnabled = registrationEnabled;
    }

    @Override
    public CurrentUser login(LoginRequest request) throws InvalidCredentialsException {
        CurrentUser user = userService.verifyCredentials(request.email(), request.password())
                .filter(User::isActive)
                .map(CurrentUser::from)
                .orElseThrow(() -> {
                    log.info("Login failed for {}", forLog(request.email()));
                    return new InvalidCredentialsException();
                });
        log.info("Login succeeded for {} (id {})", user.email(), user.id());
        return user;
    }

    @Override
    public User register(RegisterRequest request)
            throws RegistrationDisabledException, InvalidUserException, WeakPasswordException, DuplicateEmailException {
        if (!registrationEnabled) {
            throw new RegistrationDisabledException();
        }
        return userService.register(request);
    }

    @Override
    public User me(CurrentUser actor) throws NotAuthenticatedException {
        if (actor == null) {
            throw new NotAuthenticatedException();
        }
        try {
            return userService.getUser(actor, actor.id());
        } catch (AccessDeniedException | UserNotFoundException e) {
            throw new NotAuthenticatedException();
        }
    }

    private static String forLog(String value) {
        return value == null ? "-" : value.replaceAll("\\p{Cntrl}", "_");
    }
}
