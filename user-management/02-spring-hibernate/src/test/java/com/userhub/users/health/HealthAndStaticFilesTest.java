package com.userhub.users.health;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class HealthAndStaticFilesTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsOpenAndShowsAppAndDatabase() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.app.status").value("UP"))
                .andExpect(jsonPath("$.components.app.details.app").value("users-management"))
                .andExpect(jsonPath("$.components.app.details.uptimeSeconds").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.components.app.details.users").isNumber())
                .andExpect(jsonPath("$.components.diskSpace").doesNotExist());
    }

    @Test
    void onlyHealthIsExposed() throws Exception {
        mvc.perform(get("/env")).andExpect(status().isNotFound());
        mvc.perform(get("/actuator/health")).andExpect(status().isNotFound());
    }

    @Test
    void webUiIsServedWithoutLogin() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/html;charset=UTF-8"))
                .andExpect(content().string(containsString("Welcome")));
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("assets/js/app.js")));
        mvc.perform(get("/assets/js/api/client.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("X-CSRF-Token")));
    }
}
