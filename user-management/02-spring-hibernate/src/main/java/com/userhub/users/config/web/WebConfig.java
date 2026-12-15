package com.userhub.users.config.web;

import java.util.Locale;

import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.userhub.users.model.user.Role;

/** Case-insensitive ?role= filter. */
@Configuration(proxyBeanMethods = false)
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Role.class, value -> Role.valueOf(value.strip().toUpperCase(Locale.ROOT)));
    }
}
