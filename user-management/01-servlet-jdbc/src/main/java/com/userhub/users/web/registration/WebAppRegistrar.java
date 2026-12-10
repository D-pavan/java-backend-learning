package com.userhub.users.web.registration;

import com.userhub.users.config.AppConfig;
import com.userhub.users.config.AppContext;
import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.web.controller.auth.AuthController;
import com.userhub.users.web.controller.health.HealthController;
import com.userhub.users.web.controller.user.UserController;
import com.userhub.users.web.filter.auth.AuthFilter;
import com.userhub.users.web.filter.csrf.CsrfFilter;
import com.userhub.users.web.filter.log.AccessLogFilter;
import com.userhub.users.web.filter.request.RequestIdFilter;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;

public final class WebAppRegistrar {

    private static final Logger log = LoggerFactory.getLogger(WebAppRegistrar.class);

    private WebAppRegistrar() {
    }

    public static void register(ServletContext ctx, AppContext app) {
        configureSessions(ctx, app.config());
        registerFilters(ctx);
        registerServlets(ctx, app);
    }

    private static void registerFilters(ServletContext ctx) {
        addFilter(ctx, "requestId", new RequestIdFilter());
        addFilter(ctx, "accessLog", new AccessLogFilter());
        addFilter(ctx, "auth", new AuthFilter());
        addFilter(ctx, "csrf", new CsrfFilter());
    }

    private static void addFilter(ServletContext ctx, String name, Filter filter) {
        ctx.addFilter(name, filter)
                .addMappingForUrlPatterns(EnumSet.of(DispatcherType.REQUEST), true, "/*");
        log.info("Filter {} → /*", name);
    }

    private static void configureSessions(ServletContext ctx, AppConfig config) {
        ctx.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));
        ctx.setSessionTimeout(config.getInt("session.timeout.minutes"));

        SessionCookieConfig cookie = ctx.getSessionCookieConfig();
        cookie.setHttpOnly(true);
        cookie.setSecure(config.getBoolean("session.cookie.secure"));
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath(ctx.getContextPath().isEmpty() ? "/" : ctx.getContextPath());

        log.info("Sessions: cookie {} (HttpOnly, SameSite=Lax, Secure={}), timeout {} min",
                cookie.getName() == null ? "JSESSIONID" : cookie.getName(), cookie.isSecure(), ctx.getSessionTimeout());
    }

    private static void registerServlets(ServletContext ctx, AppContext app) {
        addServlet(ctx, "health", new HealthController(app.healthService()), Api.HEALTH_PATH);
        addServlet(ctx, "auth", new AuthController(app.authService()), Api.AUTH_PATH + "/*");
        addServlet(ctx, "users", new UserController(app.userService()), Api.USERS_PATH + "/*");
    }

    private static void addServlet(ServletContext ctx, String name, jakarta.servlet.Servlet servlet, String... mappings) {
        ServletRegistration.Dynamic registration = ctx.addServlet(name, servlet);
        registration.addMapping(mappings);
        registration.setLoadOnStartup(1);
        log.info("Servlet {} → {}", name, String.join(", ", mappings));
    }
}
