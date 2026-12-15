package com.userhub.users.web.controller.user;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.ChangeRoleRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.model.user.Role;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.service.user.UserService;

/** Access rules are enforced in UserService. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) Role role,
                                   @RequestParam(required = false) Boolean active) {
        return userService.listUsers(role, active);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return userService.getUser(id);
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = userService.createUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public UserResponse replace(@AuthenticationPrincipal CurrentUser actor, @PathVariable long id,
                                @Valid @RequestBody UpdateUserRequest request) {
        return userService.replaceUser(actor, id, request);
    }

    @PatchMapping("/{id}")
    public UserResponse patch(@AuthenticationPrincipal CurrentUser actor, @PathVariable long id,
                              @Valid @RequestBody PatchUserRequest request) {
        return userService.patchUser(actor, id, request);
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@AuthenticationPrincipal CurrentUser actor, @PathVariable long id,
                                   @Valid @RequestBody ChangeRoleRequest request) {
        return userService.changeRole(actor, id, request.role());
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@PathVariable long id, @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal CurrentUser actor, @PathVariable long id) {
        userService.deleteUser(actor, id);
        return ResponseEntity.noContent().build();
    }
}
