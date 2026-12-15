package com.userhub.users.config.profiles;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import com.userhub.users.config.properties.AdminProperties;
import com.userhub.users.config.properties.AuthProperties;

class ProfilesTest {

    @Nested
    @SpringBootTest
    class Dev {

        @Autowired
        private Environment env;

        @Autowired
        private AuthProperties auth;

        @Test
        void devIsTheDefaultProfile() {
            assertThat(env.getActiveProfiles()).containsExactly("dev");
        }

        @Test
        void defaultsAreLoaded() {
            assertThat(env.getProperty("server.servlet.session.timeout")).isEqualTo("30m");
            assertThat(env.getProperty("app.avatar.max-size")).isEqualTo("2MB");
            assertThat(auth).isEqualTo(new AuthProperties(true, 8));
        }

        @Test
        void devFileRaisesOurLogLevel() {
            assertThat(env.getProperty("logging.level.com.userhub")).isEqualTo("DEBUG");
        }
    }

    @Nested
    // own database: AdminSeeder adds an admin here
    @SpringBootTest(properties = {"ADMIN_EMAIL=admin@example.com", "ADMIN_PASSWORD=change-me-123",
            "DB_URL=jdbc:h2:mem:profiles-prod;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
    @ActiveProfiles("prod")
    class Prod {

        @Autowired
        private Environment env;

        @Autowired
        private AuthProperties auth;

        @Autowired
        private AdminProperties admin;

        @Test
        void prodFileOverridesTheDefaults() {
            assertThat(env.getProperty("server.servlet.session.timeout")).isEqualTo("15m");
            assertThat(env.getProperty("server.servlet.session.cookie.secure")).isEqualTo("true");
            assertThat(auth).isEqualTo(new AuthProperties(false, 12));
            assertThat(admin.required()).isTrue();
        }

        @Test
        void devFileDoesNotApply() {
            assertThat(env.getProperty("logging.level.com.userhub")).isEqualTo("INFO");
        }
    }
}
