package com.userhub.users.aop.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.service.auth.AuthService;
import com.userhub.users.service.user.UserService;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "logging.level.com.userhub=DEBUG")
class LoggingAspectTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository users;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        users.deleteAll();
    }

    @Test
    void successWritesTheEventAndTheTiming(CapturedOutput output) {
        userService.register(new RegisterRequest("Ann", "ann@example.com", "secret123"));

        assertThat(output).containsPattern("UserService +: Registered user ann@example\\.com \\(id \\d+\\)");
        assertThat(output).containsPattern("UserService\\.register took \\d+ ms \\(ok\\)");
        assertThat(output).doesNotContain("secret123");
    }

    @Test
    void aFailedCallWritesNoSuccessLine(CapturedOutput output) {
        assertThatThrownBy(() -> userService.register(new RegisterRequest("Ann", "ann@example.com", "short")))
                .isInstanceOf(WeakPasswordException.class);

        assertThat(output).doesNotContain("Registered user");
        assertThat(output).contains("UserService.register took").contains("(WeakPasswordException)");
    }

    @Test
    void onErrorLineKeepsTheRealReasonAndStaysOneLine(CapturedOutput output) {
        assertThatThrownBy(() -> authService.login(new LoginRequest("evil\nFAKE LINE", "secret123")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(output).contains("Login failed for evil_FAKE LINE: BadCredentialsException");
    }
}
