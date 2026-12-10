package com.userhub.users.web.filter.request;

import com.userhub.users.constants.AppConstants.Logging;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

public class RequestIdFilter extends HttpFilter {

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String requestId = requestIdFrom(req.getHeader(Logging.REQUEST_ID_HEADER));
        MDC.put(Logging.MDC_REQUEST_ID, requestId);
        resp.setHeader(Logging.REQUEST_ID_HEADER, requestId);
        try {
            chain.doFilter(req, resp);
        } finally {
            MDC.clear();
        }
    }

    static String requestIdFrom(String header) {
        return header != null && SAFE_ID.matcher(header).matches() ? header : UUID.randomUUID().toString();
    }
}
