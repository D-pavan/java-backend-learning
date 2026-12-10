package com.userhub.users.web.filter.csrf;

import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.constants.AppConstants.Csrf;
import com.userhub.users.constants.AppConstants.Session;
import com.userhub.users.exception.auth.CsrfTokenMismatchException;
import com.userhub.users.web.error.ExceptionMapper;
import com.userhub.users.web.request.RequestPaths;
import com.userhub.users.web.response.JsonResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

public class CsrfFilter extends HttpFilter {

    private static final Set<String> STATE_CHANGING = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Set<String> EXEMPT_PATHS = Set.of(Api.LOGIN_PATH, Api.REGISTER_PATH);

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if (needsToken(req.getMethod(), RequestPaths.pathOf(req)) && !hasValidToken(req)) {
            JsonResponses.write(resp, HttpServletResponse.SC_FORBIDDEN,
                    ExceptionMapper.toApiError(new CsrfTokenMismatchException(), req.getRequestURI()));
            return;
        }
        chain.doFilter(req, resp);
    }

    static boolean needsToken(String method, String path) {
        return STATE_CHANGING.contains(method) && !EXEMPT_PATHS.contains(path);
    }

    static boolean tokensMatch(String expected, String actual) {
        return expected != null && actual != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean hasValidToken(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(Session.CSRF_TOKEN_ATTRIBUTE);
        return tokensMatch(expected, req.getHeader(Csrf.HEADER_NAME));
    }
}
