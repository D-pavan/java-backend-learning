package com.userhub.users.service.auth;

import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.auth.RegistrationDisabledException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.user.User;
import com.userhub.users.security.context.CurrentUser;

public interface AuthService {

    CurrentUser login(LoginRequest request) throws InvalidCredentialsException;

    User register(RegisterRequest request)
            throws RegistrationDisabledException, InvalidUserException, WeakPasswordException, DuplicateEmailException;

    User me(CurrentUser actor) throws NotAuthenticatedException;
}
