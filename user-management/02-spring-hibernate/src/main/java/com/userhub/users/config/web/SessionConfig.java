package com.userhub.users.config.web;

import java.time.Duration;

import jakarta.servlet.SessionCookieConfig;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** server.servlet.session.* only applies to embedded Tomcat, so pass it to the ServletContext for the WAR. */
@Configuration(proxyBeanMethods = false)
public class SessionConfig {

    @Bean
    ServletContextInitializer sessionSettings(
            @Value("${server.servlet.session.timeout}") Duration timeout,
            @Value("${server.servlet.session.cookie.http-only}") boolean httpOnly,
            @Value("${server.servlet.session.cookie.secure}") boolean secure,
            @Value("${server.servlet.session.cookie.same-site}") String sameSite) {
        return servletContext -> {
            servletContext.setSessionTimeout((int) timeout.toMinutes());
            SessionCookieConfig cookie = servletContext.getSessionCookieConfig();
            cookie.setHttpOnly(httpOnly);
            cookie.setSecure(secure);
            cookie.setAttribute("SameSite", sameSite);
        };
    }
}
