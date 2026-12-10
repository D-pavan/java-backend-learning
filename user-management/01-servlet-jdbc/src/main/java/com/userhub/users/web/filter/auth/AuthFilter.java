package com.userhub.users.web.filter.auth;

import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.constants.AppConstants.Logging;
import com.userhub.users.constants.AppConstants.Session;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.context.SecurityContext;
import com.userhub.users.web.error.ExceptionMapper;
import com.userhub.users.web.request.RequestPaths;
import com.userhub.users.web.response.JsonResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.MDC;

import java.io.IOException;

public class AuthFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        CurrentUser user = sessionUser(req);
        if (user == null && isProtected(RequestPaths.pathOf(req))) {
            JsonResponses.write(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    ExceptionMapper.toApiError(new NotAuthenticatedException(), req.getRequestURI()));
            return;
        }
        if (user != null) {
            SecurityContext.set(user);
            MDC.put(Logging.MDC_USER_ID, String.valueOf(user.id()));
        }
        try {
            chain.doFilter(req, resp);
        } finally {
            SecurityContext.clear();
        }
    }

    static boolean isProtected(String path) {
        return path.startsWith(Api.PROTECTED_PREFIX) && !Api.PUBLIC_PATHS.contains(path);
    }

    private static CurrentUser sessionUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (CurrentUser) session.getAttribute(Session.CURRENT_USER_ATTRIBUTE);
    }
}
