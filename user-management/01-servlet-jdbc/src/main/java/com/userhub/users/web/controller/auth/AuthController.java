package com.userhub.users.web.controller.auth;

import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.constants.AppConstants.Session;
import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.auth.response.AuthResponse;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.request.RouteNotFoundException;
import com.userhub.users.mapper.user.UserMapper;
import com.userhub.users.model.user.User;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.csrf.CsrfTokenGenerator;
import com.userhub.users.service.auth.AuthService;
import com.userhub.users.web.controller.base.BaseController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Objects;

public class AuthController extends BaseController {

    private final transient AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        switch (Objects.requireNonNullElse(req.getPathInfo(), "")) {
            case "/login" -> login(req, resp);
            case "/logout" -> logout(req, resp);
            case "/register" -> register(req, resp);
            default -> throw new RouteNotFoundException(req.getRequestURI());
        }
    }

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        if (!"/me".equals(req.getPathInfo())) {
            throw new RouteNotFoundException(req.getRequestURI());
        }
        User user = authService.me(currentUser());
        writeJson(resp, HttpServletResponse.SC_OK, new AuthResponse(UserMapper.toResponse(user),
                (String) req.getSession(false).getAttribute(Session.CSRF_TOKEN_ATTRIBUTE)));
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        CurrentUser user = authService.login(readJson(req, LoginRequest.class));

        HttpSession session = req.getSession(true);
        req.changeSessionId();
        session.setAttribute(Session.CURRENT_USER_ATTRIBUTE, user);
        String csrfToken = CsrfTokenGenerator.generate();
        session.setAttribute(Session.CSRF_TOKEN_ATTRIBUTE, csrfToken);

        writeJson(resp, HttpServletResponse.SC_OK,
                new AuthResponse(UserMapper.toResponse(authService.me(user)), csrfToken));
    }

    private void logout(HttpServletRequest req, HttpServletResponse resp) throws AppException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(Session.CURRENT_USER_ATTRIBUTE) == null) {
            throw new NotAuthenticatedException();
        }
        session.invalidate();
        noContent(resp);
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        User user = authService.register(readJson(req, RegisterRequest.class));
        created(req, resp, Api.USERS_PATH + "/" + user.getId(), UserMapper.toResponse(user));
    }
}
