package com.userhub.users.web.controller.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.user.Role;
import com.userhub.users.service.user.UserService;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UserResponse ANN =
            new UserResponse(7, "Ann", "ann@example.com", Role.USER, true, NOW, NOW, null);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService userService;

    @Test
    void listPassesFiltersAndRoleIsCaseInsensitive() throws Exception {
        when(userService.listUsers(Role.ADMIN, true)).thenReturn(List.of(ANN));

        mvc.perform(get("/api/users").param("role", "admin").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].email").value("ann@example.com"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-01T10:00:00Z"))
                .andExpect(jsonPath("$[0].avatar").isEmpty());
    }

    @Test
    void getUnknownUserIs404() throws Exception {
        when(userService.getUser(9)).thenThrow(new UserNotFoundException(9));

        mvc.perform(get("/api/users/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(ANN);

        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Ann", "email": "ann@example.com", "password": "secret123"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/users/7"))
                .andExpect(jsonPath("$.name").value("Ann"));
    }

    @Test
    void invalidBodyNeverReachesTheService() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Ann\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("email is required"));
        verifyNoInteractions(userService);
    }

    @Test
    void changeRoleUsesPatch() throws Exception {
        when(userService.changeRole(isNull(), eq(7L), eq(Role.ADMIN))).thenReturn(ANN);

        mvc.perform(patch("/api/users/7/role").contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"ADMIN\"}"))
                .andExpect(status().isOk());
        verify(userService).changeRole(isNull(), eq(7L), eq(Role.ADMIN));
    }

    @Test
    void changePasswordIs204() throws Exception {
        mvc.perform(patch("/api/users/7/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"secret123\", \"newPassword\": \"better456\"}"))
                .andExpect(status().isNoContent());
        verify(userService).changePassword(eq(7L), eq(new ChangePasswordRequest("secret123", "better456")));
    }

    @Test
    void deleteIs204() throws Exception {
        mvc.perform(delete("/api/users/7")).andExpect(status().isNoContent());
        verify(userService).deleteUser(isNull(), eq(7L));
    }
}
