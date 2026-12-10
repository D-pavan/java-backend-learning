package com.userhub.users.web.controller.user;

import com.userhub.users.constants.AppConstants.Api;
import com.userhub.users.constants.AppConstants.Avatar;
import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.ChangeRoleRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.request.RouteNotFoundException;
import com.userhub.users.mapper.user.UserMapper;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.service.user.UserService;
import com.userhub.users.service.user.query.UserFilter;
import com.userhub.users.web.controller.base.BaseController;
import com.userhub.users.web.controller.base.PathParams;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class UserController extends BaseController {

    private static final String AVATAR = "avatar";

    private final transient UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        PathParams path = PathParams.parse(req.getPathInfo());
        if (path.isRoot()) {
            UserFilter filter = new UserFilter(enumParam(req, "role", Role.class), booleanParam(req, "active"));
            writeJson(resp, HttpServletResponse.SC_OK,
                    UserMapper.toResponses(userService.listUsers(currentUser(), filter)));
        } else if (path.isId()) {
            writeJson(resp, HttpServletResponse.SC_OK, UserMapper.toResponse(userService.getUser(currentUser(), path.id())));
        } else if (path.isAction(AVATAR)) {
            AvatarImage image = userService.getAvatar(currentUser(), path.id());
            writeBytes(resp, image.type().mediaType(), image.data(), Avatar.CACHE_MAX_AGE_SECONDS);
        } else {
            throw new RouteNotFoundException(req.getRequestURI());
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        if (!PathParams.parse(req.getPathInfo()).isRoot()) {
            throw new RouteNotFoundException(req.getRequestURI());
        }
        User created = userService.createUser(currentUser(), readJson(req, CreateUserRequest.class));
        created(req, resp, Api.USERS_PATH + "/" + created.getId(), UserMapper.toResponse(created));
    }

    @Override
    protected void put(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        PathParams path = PathParams.parse(req.getPathInfo());
        if (path.isAction(AVATAR)) {
            User updated = userService.uploadAvatar(currentUser(), path.id(), readBytes(req, Avatar.MAX_BYTES));
            writeJson(resp, HttpServletResponse.SC_OK, UserMapper.toResponse(updated));
            return;
        }
        if (!path.isId()) {
            throw new RouteNotFoundException(req.getRequestURI());
        }
        User updated = userService.replaceUser(currentUser(), path.id(), readJson(req, UpdateUserRequest.class));
        writeJson(resp, HttpServletResponse.SC_OK, UserMapper.toResponse(updated));
    }

    @Override
    protected void patch(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        PathParams path = PathParams.parse(req.getPathInfo());
        if (path.isId()) {
            User updated = userService.patchUser(currentUser(), path.id(), readJson(req, PatchUserRequest.class));
            writeJson(resp, HttpServletResponse.SC_OK, UserMapper.toResponse(updated));
        } else if (path.isAction("role")) {
            ChangeRoleRequest body = readJson(req, ChangeRoleRequest.class);
            User updated = userService.changeRole(currentUser(), path.id(), body.role());
            writeJson(resp, HttpServletResponse.SC_OK, UserMapper.toResponse(updated));
        } else if (path.isAction("password")) {
            userService.changePassword(currentUser(), path.id(), readJson(req, ChangePasswordRequest.class));
            noContent(resp);
        } else {
            throw new RouteNotFoundException(req.getRequestURI());
        }
    }

    @Override
    protected void delete(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        PathParams path = PathParams.parse(req.getPathInfo());
        if (path.isAction(AVATAR)) {
            userService.deleteAvatar(currentUser(), path.id());
        } else {
            userService.deleteUser(currentUser(), requireId(req).id());
        }
        noContent(resp);
    }

    private static PathParams requireId(HttpServletRequest req) throws RouteNotFoundException {
        PathParams path = PathParams.parse(req.getPathInfo());
        if (!path.isId()) {
            throw new RouteNotFoundException(req.getRequestURI());
        }
        return path;
    }
}
