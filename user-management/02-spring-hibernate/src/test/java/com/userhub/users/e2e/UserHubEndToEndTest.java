package com.userhub.users.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class UserHubEndToEndTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 1, 2, 3, 4};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    private record Login(MockHttpSession session, String csrf, long id) {

        MockHttpServletRequestBuilder sign(MockHttpServletRequestBuilder request) {
            return request.session(session).header("X-CSRF-Token", csrf);
        }
    }

    @BeforeEach
    void createAdmin() {
        users.deleteAll();
        users.save(new User("Ann Admin", "ann@example.com", encoder.encode("ann-pass-123"), Role.ADMIN));
    }

    @AfterEach
    void cleanUp() {
        users.deleteAll();
    }

    @Test
    void theWholeAppWorksTogether() throws Exception {
        // 1. health and UI
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/")).andExpect(status().isOk());

        // 2. register (no session yet)
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Carol", "email": "Carol@Example.com", "password": "carol-pass-1"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("carol@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        // 3. login
        Login carol = login("carol@example.com", "carol-pass-1");
        mvc.perform(get("/api/auth/me").session(carol.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Carol"));

        // 4. USER limits and CSRF
        mvc.perform(get("/api/users").session(carol.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(patch("/api/users/{id}", carol.id()).session(carol.session())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Carol C\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
        mvc.perform(carol.sign(patch("/api/users/{id}", carol.id()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Carol C\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Carol C"));

        // 5. avatar
        mvc.perform(carol.sign(put("/api/users/{id}/avatar", carol.id())).contentType(MediaType.IMAGE_PNG).content(PNG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar.mediaType").value("image/png"));
        byte[] back = mvc.perform(get("/api/users/{id}/avatar", carol.id()).session(carol.session()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(back).isEqualTo(PNG);

        // 6. admin CRUD
        Login ann = login("ann@example.com", "ann-pass-123");
        mvc.perform(get("/api/users").session(ann.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/users").param("role", "user").session(ann.session()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("carol@example.com"));
        String dave = """
                {"name": "Dave", "email": "dave@example.com", "password": "dave-pass-1", "role": "USER"}""";
        MvcResult created = mvc.perform(ann.sign(post("/api/users")).contentType(MediaType.APPLICATION_JSON).content(dave))
                .andExpect(status().isCreated())
                .andReturn();
        long daveId = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(ann.sign(post("/api/users")).contentType(MediaType.APPLICATION_JSON).content(dave))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));

        // 7. last admin
        mvc.perform(ann.sign(patch("/api/users/{id}", ann.id()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\": false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ADMIN"));

        // 8. promotion applies to the open session
        mvc.perform(ann.sign(patch("/api/users/{id}/role", carol.id()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(get("/api/users").session(carol.session())).andExpect(status().isOk());

        // 9. delete
        mvc.perform(ann.sign(delete("/api/users/{id}", daveId))).andExpect(status().isNoContent());
        mvc.perform(get("/api/users/{id}", daveId).session(ann.session()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mvc.perform(ann.sign(delete("/api/users/{id}", carol.id()))).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(carol.session())).andExpect(status().isUnauthorized());

        // 10. logout
        mvc.perform(ann.sign(post("/api/auth/logout"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(ann.session())).andExpect(status().isUnauthorized());
    }

    private Login login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        return new Login((MockHttpSession) result.getRequest().getSession(false),
                JsonPath.read(body, "$.csrfToken"),
                ((Number) JsonPath.read(body, "$.user.id")).longValue());
    }
}
