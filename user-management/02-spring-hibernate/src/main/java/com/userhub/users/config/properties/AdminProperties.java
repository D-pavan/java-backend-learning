package com.userhub.users.config.properties;

import jakarta.validation.constraints.AssertTrue;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/** First admin, created at startup when there are no users. Required in prod. */
@Validated
@ConfigurationProperties("app.admin")
public record AdminProperties(
        @DefaultValue("false") boolean required,
        String email,
        String password,
        @DefaultValue("Administrator") String name
) {

    public boolean isConfigured() {
        return StringUtils.hasText(email) && StringUtils.hasText(password);
    }

    // Checked at startup through @Validated.
    @AssertTrue(message = "ADMIN_EMAIL and ADMIN_PASSWORD must be set (app.admin.required is true)")
    public boolean isConfiguredWhenRequired() {
        return !required || isConfigured();
    }

    // Keep the password out of logs.
    @Override
    public String toString() {
        return "AdminProperties[required=" + required + ", email=" + email + ", password=***, name=" + name + "]";
    }
}
