package com.userhub.users.web.controller.avatar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.AvatarImageRepository;
import com.userhub.users.repository.avatar.AvatarRepository;
import com.userhub.users.repository.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AvatarFlowTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] GIF = {'G', 'I', 'F', '8', '9', 'a', 4, 5};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private AvatarRepository avatars;

    @Autowired
    private AvatarImageRepository images;

    @Autowired
    private PasswordEncoder encoder;

    private long annId;
    private long bobId;

    private record Login(MockHttpSession session, String csrfToken) {
    }

    @BeforeEach
    void createUsers() {
        users.deleteAll();
        avatars.deleteAll();
        annId = users.save(new User("Ann", "ann@example.com", encoder.encode("secret123"), Role.ADMIN)).getId();
        bobId = users.save(new User("Bob", "bob@example.com", encoder.encode("secret123"), Role.USER)).getId();
    }

    @AfterEach
    void cleanUp() {
        users.deleteAll();
        avatars.deleteAll();
    }

    @Test
    void uploadThenFetchTheSameBytesWithCacheHeaders() throws Exception {
        Login bob = login("bob@example.com");

        send(bob, put("/api/users/" + bobId + "/avatar").contentType(MediaType.IMAGE_PNG).content(PNG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar.mediaType").value("image/png"))
                .andExpect(jsonPath("$.avatar.sizeBytes").value(PNG.length))
                .andExpect(jsonPath("$.avatar.url").value(org.hamcrest.Matchers.startsWith("api/users/" + bobId + "/avatar?v=")));

        send(bob, get("/api/users/" + bobId + "/avatar"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("Cache-Control", "max-age=86400, private"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void theTypeComesFromTheBytesNotTheHeader() throws Exception {
        Login bob = login("bob@example.com");

        // curl's default content type
        send(bob, put("/api/users/" + bobId + "/avatar").contentType(MediaType.APPLICATION_FORM_URLENCODED).content(GIF))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar.mediaType").value("image/gif"));
        send(bob, put("/api/users/" + bobId + "/avatar").contentType(MediaType.IMAGE_PNG).content("hello".getBytes()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_AVATAR"))
                .andExpect(jsonPath("$.errors[0]").value("image must be PNG, JPEG, GIF or WEBP"));
    }

    @Test
    void tooLargeIs413() throws Exception {
        byte[] big = new byte[2 * 1024 * 1024 + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        send(login("bob@example.com"), put("/api/users/" + bobId + "/avatar").content(big))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("REQUEST_TOO_LARGE"));
    }

    @Test
    void replacingOrDeletingRemovesTheOldRows() throws Exception {
        Login bob = login("bob@example.com");
        String url = "/api/users/" + bobId + "/avatar";

        send(bob, put(url).content(PNG)).andExpect(status().isOk());
        send(bob, put(url).content(GIF)).andExpect(status().isOk());
        assertThat(avatars.count()).isEqualTo(1);
        assertThat(images.count()).isEqualTo(1);

        send(bob, delete(url)).andExpect(status().isNoContent());
        assertThat(avatars.count()).isZero();
        assertThat(images.count()).isZero();
        send(bob, get(url)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("AVATAR_NOT_FOUND"));
        send(bob, delete(url)).andExpect(status().isNotFound());
    }

    @Test
    void deletingTheUserDeletesTheirPicture() throws Exception {
        send(login("bob@example.com"), put("/api/users/" + bobId + "/avatar").content(PNG)).andExpect(status().isOk());

        send(login("ann@example.com"), delete("/api/users/" + bobId)).andExpect(status().isNoContent());

        assertThat(avatars.count()).isZero();
        assertThat(images.count()).isZero();
    }

    @Test
    void sameAccessRulesAsTheAccount() throws Exception {
        Login bob = login("bob@example.com");
        send(bob, get("/api/users/" + annId + "/avatar"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only view your own account"));
        send(bob, put("/api/users/" + annId + "/avatar").content(PNG))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only update your own account"));

        Login ann = login("ann@example.com");
        send(ann, put("/api/users/" + bobId + "/avatar").content(PNG)).andExpect(status().isOk());
        send(ann, get("/api/users/" + bobId + "/avatar")).andExpect(status().isOk());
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
}
