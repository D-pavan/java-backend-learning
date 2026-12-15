package com.userhub.users.web.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.userhub.users.dto.user.request.ChangeRoleRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mvc;

    @TestConfiguration
    static class Endpoints {
        @Bean
        TestController testController(Validator validator) {
            return new TestController(validator);
        }
    }

    @RestController
    static class TestController {
        private final Validator validator;

        TestController(Validator validator) {
            this.validator = validator;
        }

        @GetMapping("/test/bad-entity")
        String badEntity() {
            User user = new User(" ", "not-an-email", "hash", Role.USER);
            throw new ConstraintViolationException(validator.validate(user));
        }
        @GetMapping("/test/users/{id}")
        String user(@PathVariable long id) {
            throw new UserNotFoundException(id);
        }

        @GetMapping("/test/users")
        String search(@RequestParam(required = false) Role role, @RequestParam(required = false) Boolean active) {
            return "ok";
        }

        @PostMapping("/test/users")
        String create(@Valid @RequestBody CreateUserRequest body) {
            return "ok";
        }

        @PutMapping("/test/users/{id}")
        String replace(@PathVariable long id, @Valid @RequestBody UpdateUserRequest body) {
            return "ok";
        }

        @PatchMapping("/test/users/{id}")
        String patchUser(@PathVariable long id, @Valid @RequestBody PatchUserRequest body) {
            return "ok";
        }

        @PutMapping("/test/users/{id}/role")
        String role(@PathVariable long id, @Valid @RequestBody ChangeRoleRequest body) {
            return "ok";
        }

        @GetMapping("/test/collision")
        String collision() {
            throw new ObjectOptimisticLockingFailureException(User.class, 1L);
        }

        @GetMapping("/test/boom")
        String boom() {
            throw new IllegalStateException("secret detail");
        }
    }

    @Test
    void appExceptionUsesItsOwnStatusAndCode() throws Exception {
        mvc.perform(get("/test/users/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("No user with id 42"))
                .andExpect(jsonPath("$.errors", empty()))
                .andExpect(jsonPath("$.path").value("/test/users/42"))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void invalidFieldsAreListedInFieldOrder() throws Exception {
        postJson("/test/users", """
                {"name": "   ", "email": "not-an-email", "password": "x"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_USER"))
                .andExpect(jsonPath("$.errors[0]").value("name is required"))
                .andExpect(jsonPath("$.errors[1]").value("email must look like name@example.com"))
                .andExpect(jsonPath("$.message").value("name is required; email must look like name@example.com"));
    }

    @Test
    void missingRequiredFields() throws Exception {
        mvc.perform(put("/test/users/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("name is required"))
                .andExpect(jsonPath("$.errors[1]").value("email is required"))
                .andExpect(jsonPath("$.errors[2]").value("active is required"));
    }

    @Test
    void nameRules() throws Exception {
        postJson("/test/users", "{\"name\": \"" + "a".repeat(101) + "\", \"email\": \"a@b.co\"}")
                .andExpect(jsonPath("$.errors[0]").value("name must be at most 100 characters"));
        postJson("/test/users", "{\"name\": \"bad\\u0007name\", \"email\": \"a@b.co\"}")
                .andExpect(jsonPath("$.errors[0]").value("name must not contain control characters"));
    }

    @Test
    void patchNeedsAtLeastOneField() throws Exception {
        mvc.perform(patch("/test/users/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("send at least one of name, email, active"));
    }

    @Test
    void patchChecksOnlyTheFieldsSent() throws Exception {
        mvc.perform(patch("/test/users/1").contentType(MediaType.APPLICATION_JSON).content("{\"active\": false}"))
                .andExpect(status().isOk());
    }

    @Test
    void roleIsRequired() throws Exception {
        mvc.perform(put("/test/users/1/role").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value("INVALID_USER"))
                .andExpect(jsonPath("$.errors[0]").value("role is required"));
    }

    @Test
    void entityRejectedBeforeSavingIsA400InFieldOrder() throws Exception {
        mvc.perform(get("/test/bad-entity"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_USER"))
                .andExpect(jsonPath("$.errors[0]").value("name is required"))
                .andExpect(jsonPath("$.errors[1]").value("email must look like name@example.com"));
    }

    @Test
    void unknownFieldIsRejected() throws Exception {
        postJson("/test/users", "{\"name\": \"Ann\", \"email\": \"a@b.co\", \"nickname\": \"x\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors[0]").value("unknown field 'nickname'"));
    }

    @Test
    void wrongValueTypeNamesTheField() throws Exception {
        mvc.perform(put("/test/users/1/role").contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"BOSS\"}"))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors[0]").value("invalid value for 'role'"));
    }

    @Test
    void brokenOrMissingBody() throws Exception {
        postJson("/test/users", "{\"name\": ")
                .andExpect(jsonPath("$.errors[0]").value("request body is not valid JSON"));
        postJson("/test/users", "")
                .andExpect(jsonPath("$.errors[0]").value("request body is required"));
        postJson("/test/users", "[]")
                .andExpect(jsonPath("$.errors[0]").value("request body is required and must be a JSON object"));
    }

    @Test
    void unknownRoute() throws Exception {
        mvc.perform(get("/test/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("No endpoint for /test/nothing-here"));
    }

    @Test
    void nonNumericIdIsAnUnknownRoute() throws Exception {
        mvc.perform(get("/test/users/abc"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"));
    }

    @Test
    void badQueryParameters() throws Exception {
        mvc.perform(get("/test/users").param("role", "BOSS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("'role' must be one of [ADMIN, USER]"));
        mvc.perform(get("/test/users").param("active", "maybe"))
                .andExpect(jsonPath("$.errors[0]").value("'active' must be true or false"));
    }

    @Test
    void wrongMethod() throws Exception {
        mvc.perform(delete("/test/users"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("DELETE is not supported here"));
    }

    @Test
    void wrongContentType() throws Exception {
        mvc.perform(post("/test/users").contentType(MediaType.TEXT_PLAIN).content("hi"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void concurrentUpdateIsA409() throws Exception {
        mvc.perform(get("/test/collision"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE"));
    }

    @Test
    void unexpectedErrorHidesTheDetail() throws Exception {
        mvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Something went wrong; it has been logged"));
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
