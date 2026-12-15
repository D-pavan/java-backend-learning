package com.userhub.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.userhub.users.config.properties.AuthProperties;
import com.userhub.users.web.filter.log.RequestLoggingFilter;

@SpringBootTest
@AutoConfigureMockMvc
class UserHubApplicationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AuthProperties authProperties;

    @Test
    void contextStartsAndTheApiNeedsALogin() throws Exception {
        mvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"));
    }

    @Test
    void propertiesAreBeansThatCanBeInjected() {
        assertThat(authProperties).isNotNull();
    }

    @Test
    void everyResponseGetsARequestId() throws Exception {
        String id = mvc.perform(get("/api/users"))
                .andExpect(header().exists(RequestLoggingFilter.REQUEST_ID_HEADER))
                .andReturn().getResponse().getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        assertThat(id).hasSize(8);
    }

    @Test
    void aSafeCallerRequestIdIsReused() throws Exception {
        mvc.perform(get("/api/users").header(RequestLoggingFilter.REQUEST_ID_HEADER, "abc-123"))
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, "abc-123"));
    }

    @Test
    void anUnsafeCallerRequestIdIsReplaced() throws Exception {
        mvc.perform(get("/api/users").header(RequestLoggingFilter.REQUEST_ID_HEADER, "bad id\nwith newline"))
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER,
                        org.hamcrest.Matchers.matchesPattern("[0-9a-f]{8}")));
    }
}
