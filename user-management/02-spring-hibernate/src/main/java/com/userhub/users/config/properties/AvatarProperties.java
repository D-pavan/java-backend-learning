package com.userhub.users.config.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties("app.avatar")
public record AvatarProperties(
        @DefaultValue("2MB") DataSize maxSize,
        @DefaultValue("24h") Duration cacheMaxAge
) {
}
