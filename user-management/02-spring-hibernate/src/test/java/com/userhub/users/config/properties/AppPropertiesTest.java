package com.userhub.users.config.properties;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.util.unit.DataSize;

class AppPropertiesTest {

    @EnableConfigurationProperties({AuthProperties.class, AdminProperties.class, AvatarProperties.class})
    static class Config {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Config.class);

    @Test
    void defaultsApplyWhenNothingIsSet() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(AuthProperties.class)).isEqualTo(new AuthProperties(true, 8));
            AdminProperties admin = context.getBean(AdminProperties.class);
            assertThat(admin.required()).isFalse();
            assertThat(admin.name()).isEqualTo("Administrator");
            assertThat(admin.isConfigured()).isFalse();
            assertThat(context.getBean(AvatarProperties.class))
                    .isEqualTo(new AvatarProperties(DataSize.ofMegabytes(2), Duration.ofHours(24)));
        });
    }

    @Test
    void readableValuesAreConverted() {
        runner.withPropertyValues(
                        "app.auth.self-registration=false",
                        "app.auth.password-min-length=12",
                        "app.avatar.max-size=512KB",
                        "app.avatar.cache-max-age=10m")
                .run(context -> {
                    assertThat(context.getBean(AuthProperties.class)).isEqualTo(new AuthProperties(false, 12));
                    assertThat(context.getBean(AvatarProperties.class))
                            .isEqualTo(new AvatarProperties(DataSize.ofKilobytes(512), Duration.ofMinutes(10)));
                });
    }

    @Test
    void requiredAdminWithoutCredentialsStopsStartup() {
        runner.withPropertyValues("app.admin.required=true", "app.admin.email=admin@example.com")
                .run(context -> assertThat(context).getFailure()
                        .rootCause().hasMessageContaining("ADMIN_EMAIL and ADMIN_PASSWORD must be set"));
    }

    @Test
    void requiredAdminWithCredentialsStarts() {
        runner.withPropertyValues("app.admin.required=true",
                        "app.admin.email=admin@example.com", "app.admin.password=secret-123")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(AdminProperties.class).isConfigured()).isTrue();
                });
    }

    @Test
    void passwordMinLengthOutOfRangeStopsStartup() {
        runner.withPropertyValues("app.auth.password-min-length=0")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void toStringHidesThePassword() {
        AdminProperties admin = new AdminProperties(true, "a@example.com", "secret-123", "Admin");
        assertThat(admin.toString()).doesNotContain("secret-123").contains("password=***");
    }
}
