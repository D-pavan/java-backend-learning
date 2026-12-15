package com.userhub.users.config.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.auth")
public record AuthProperties(
        @DefaultValue("true") boolean selfRegistration,
        @DefaultValue("8") @Min(1) @Max(128) int passwordMinLength
) {
}
