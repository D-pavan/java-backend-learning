package com.userhub.users.security.handler;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import com.userhub.users.exception.auth.CsrfTokenMismatchException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.web.error.ApiErrorWriter;

@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final ApiErrorWriter writer;
    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

    public JsonAccessDeniedHandler(ApiErrorWriter writer) {
        this.writer = writer;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        boolean loggedIn = trustResolver.isAuthenticated(SecurityContextHolder.getContext().getAuthentication());
        // Spring checks CSRF before login; report "not logged in" first.
        if (!loggedIn && request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            writer.write(request, response, new NotAuthenticatedException());
        } else if (e instanceof CsrfException) {
            writer.write(request, response, new CsrfTokenMismatchException());
        } else {
            writer.write(request, response,
                    new com.userhub.users.exception.auth.AccessDeniedException("Access denied"));
        }
    }
}
