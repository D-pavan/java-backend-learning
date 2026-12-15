package com.userhub.users.security.access;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    private long annId;
    private long bobId;
    private long carlId;

    private record Login(MockHttpSession session, String csrfToken) {
    }

    @BeforeEach
    void createUsers() {
        users.deleteAll();
        annId = save("Ann", "ann@example.com", Role.ADMIN);
        bobId = save("Bob", "bob@example.com", Role.USER);
        carlId = save("Carl", "carl@example.com", Role.USER);
    }

    @AfterEach
    void cleanUp() {
        users.deleteAll();
    }

    @Test
    void aUserCannotListOrCreateUsers() throws Exception {
        Login bob = login("bob@example.com");

        denied(send(bob, get("/api/users")), "Only an ADMIN can list users");
        denied(send(bob, post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                {"name": "Dan", "email": "dan@example.com", "password": "secret123"}""")),
                "Only an ADMIN can create users");
    }

    @Test
    void aUserSeesOnlyTheirOwnAccount() throws Exception {
        Login bob = login("bob@example.com");

        send(bob, get("/api/users/" + bobId)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Bob"));
        denied(send(bob, get("/api/users/" + carlId)), "You can only view your own account");
        // checked before the lookup, so ids cannot be probed
        denied(send(bob, get("/api/users/999999")), "You can only view your own account");
    }

    @Test
    void aUserUpdatesOnlyTheirOwnProfileAndNeverTheActiveFlag() throws Exception {
        Login bob = login("bob@example.com");

        send(bob, patchJson("/api/users/" + bobId, "{\"name\": \"Bobby\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Bobby"));
        denied(send(bob, patchJson("/api/users/" + carlId, "{\"name\": \"X\"}")), "You can only update your own account");
        denied(send(bob, patchJson("/api/users/" + bobId, "{\"active\": false}")),
                "Only an ADMIN can activate or deactivate an account");
    }

    @Test
    void onlyAnAdminChangesRolesAndNeverTheirOwn() throws Exception {
        denied(send(login("bob@example.com"), patchJson("/api/users/" + carlId + "/role", "{\"role\": \"ADMIN\"}")),
                "Only an ADMIN can change roles");

        Login ann = login("ann@example.com");
        denied(send(ann, patchJson("/api/users/" + annId + "/role", "{\"role\": \"USER\"}")),
                "You cannot change your own role");
        send(ann, patchJson("/api/users/" + carlId + "/role", "{\"role\": \"ADMIN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void passwordsAreChangedOnlyByTheirOwner() throws Exception {
        denied(send(login("ann@example.com"), patchJson("/api/users/" + bobId + "/password",
                "{\"currentPassword\": \"secret123\", \"newPassword\": \"better456\"}")),
                "You can only change your own password");

        send(login("bob@example.com"), patchJson("/api/users/" + bobId + "/password",
                "{\"currentPassword\": \"secret123\", \"newPassword\": \"better456\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void onlyAnAdminDeletesAndNeverThemselves() throws Exception {
        denied(send(login("bob@example.com"), delete("/api/users/" + carlId)), "Only an ADMIN can delete users");

        Login ann = login("ann@example.com");
        denied(send(ann, delete("/api/users/" + annId)), "You cannot delete your own account");
        send(ann, delete("/api/users/" + carlId)).andExpect(status().isNoContent());
    }

    @Test
    void aDeactivatedUserLosesAccessOnTheNextRequest() throws Exception {
        Login bob = login("bob@example.com");
        send(bob, get("/api/users/" + bobId)).andExpect(status().isOk());

        Login ann = login("ann@example.com");
        send(ann, patchJson("/api/users/" + bobId, "{\"active\": false}")).andExpect(status().isOk());

        send(bob, get("/api/users/" + bobId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"));
    }

    @Test
    void aDeletedUserLosesAccessOnTheNextRequest() throws Exception {
        Login bob = login("bob@example.com");
        send(login("ann@example.com"), delete("/api/users/" + bobId)).andExpect(status().isNoContent());

        send(bob, get("/api/users/" + bobId)).andExpect(status().isUnauthorized());
    }

    @Test
    void aRoleChangeCountsWithoutLoggingInAgain() throws Exception {
        Login bob = login("bob@example.com");
        denied(send(bob, get("/api/users")), "Only an ADMIN can list users");

        send(login("ann@example.com"), patchJson("/api/users/" + bobId + "/role", "{\"role\": \"ADMIN\"}"))
                .andExpect(status().isOk());

        send(bob, get("/api/users")).andExpect(status().isOk());
    }

    private long save(String name, String email, Role role) {
        return users.save(new User(name, email, encoder.encode("secret123"), role)).getId();
    }

    private Login login(String email) throws Exception {
        MockHttpSession session = new MockHttpSession();
        MvcResult result = mvc.perform(post("/api/auth/login").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return new Login(session, JsonPath.read(result.getResponse().getContentAsString(), "$.csrfToken"));
    }

    private ResultActions send(Login login, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.session(login.session()).header("X-CSRF-Token", login.csrfToken()));
    }

    private static MockHttpServletRequestBuilder patchJson(String url, String json) {
        return patch(url).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private static void denied(ResultActions result, String message) throws Exception {
        result.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value(message));
    }
}
