package com.userhub.users.config.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.logging")
public record LoggingProperties(
        @DefaultValue("500ms") Duration slowCall
) {
}
