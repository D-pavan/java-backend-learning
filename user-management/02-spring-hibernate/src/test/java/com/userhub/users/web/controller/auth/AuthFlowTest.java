package com.userhub.users.web.controller.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowTest {

    private static final String NEW_USER = """
            {"name": "Bob", "email": "bob@example.com", "password": "secret123"}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    private record Login(MockHttpSession session, String csrfToken) {
    }

    @BeforeEach
    void createAnn() {
        users.deleteAll();
        users.save(new User("Ann", "ann@example.com", encoder.encode("secret123"), Role.ADMIN));
    }

    @AfterEach
    void cleanUp() {
        users.deleteAll();
    }

    @Test
    void apiNeedsALogin() throws Exception {
        mvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Login required"));
    }

    @Test
    void writeWithoutLoginIs401NotACsrfError() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"));
    }

    @Test
    void wrongPasswordUnknownEmailAndInactiveUserAllGetTheSameAnswer() throws Exception {
        User inactive = new User("Ina", "ina@example.com", encoder.encode("secret123"), Role.USER);
        inactive.setActive(false);
        users.save(inactive);

        for (String body : new String[] {
                "{\"email\": \"ann@example.com\", \"password\": \"wrong-pass1\"}",
                "{\"email\": \"nobody@example.com\", \"password\": \"secret123\"}",
                "{\"email\": \"ina@example.com\", \"password\": \"secret123\"}",
                "{}"}) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
    }

    @Test
    void loginChangesTheSessionIdAndReturnsUserAndToken() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String idBeforeLogin = session.getId();

        mvc.perform(post("/api/auth/login").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"ANN@example.com\", \"password\": \"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("ann@example.com"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.csrfToken").isNotEmpty());

        assertThat(session.getId()).isNotEqualTo(idBeforeLogin);
    }

    @Test
    void writesNeedTheSessionsCsrfToken() throws Exception {
        Login ann = login("ann@example.com", "secret123");

        mvc.perform(post("/api/users").session(ann.session()).contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
        mvc.perform(post("/api/users").session(ann.session()).header("X-CSRF-Token", "forged")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/users").session(ann.session()).header("X-CSRF-Token", ann.csrfToken())
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
                .andExpect(status().isCreated());
    }

    @Test
    void meReturnsTheUserAndTheSameToken() throws Exception {
        Login ann = login("ann@example.com", "secret123");

        mvc.perform(get("/api/auth/me").session(ann.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Ann"))
                .andExpect(jsonPath("$.csrfToken").value(ann.csrfToken()));
    }

    @Test
    void logoutNeedsTheTokenAndEndsTheSession() throws Exception {
        Login ann = login("ann@example.com", "secret123");

        mvc.perform(post("/api/auth/logout").session(ann.session()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").session(ann.session()).header("X-CSRF-Token", ann.csrfToken()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(ann.session()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerNeedsNoLoginAndDoesNotLogIn() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/users/")))
                .andExpect(jsonPath("$.role").value("USER"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        ResultActions me = session == null ? mvc.perform(get("/api/auth/me")) : mvc.perform(get("/api/auth/me").session(session));
        me.andExpect(status().isUnauthorized());
    }

    @Test
    void aUserDeactivatedAfterLoginIsNoLongerLoggedInOnMe() throws Exception {
        users.save(new User("Bob", "bob@example.com", encoder.encode("secret123"), Role.USER));
        Login bob = login("bob@example.com", "secret123");

        User stored = users.findByEmail("bob@example.com").orElseThrow();
        stored.setActive(false);
        users.save(stored);

        mvc.perform(get("/api/auth/me").session(bob.session()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"));
    }

    private Login login(String email, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        MvcResult result = mvc.perform(post("/api/auth/login").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.csrfToken");
        return new Login(session, token);
    }
}
