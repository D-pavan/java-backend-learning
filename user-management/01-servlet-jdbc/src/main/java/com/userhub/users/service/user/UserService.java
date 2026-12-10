package com.userhub.users.service.user;

import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.avatar.AvatarNotFoundException;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidCurrentPasswordException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.service.user.query.UserFilter;

import java.util.List;
import java.util.Optional;

public interface UserService {

    long countUsers();

    User createInitialAdmin(String name, String email, String rawPassword)
            throws InvalidUserException, WeakPasswordException, DuplicateEmailException;

    User register(RegisterRequest request) throws InvalidUserException, WeakPasswordException, DuplicateEmailException;

    Optional<User> verifyCredentials(String email, String rawPassword);

    List<User> listUsers(CurrentUser actor, UserFilter filter) throws NotAuthenticatedException, AccessDeniedException;

    User getUser(CurrentUser actor, long id) throws NotAuthenticatedException, AccessDeniedException, UserNotFoundException;

    User createUser(CurrentUser actor, CreateUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, InvalidUserException, WeakPasswordException, DuplicateEmailException;

    User replaceUser(CurrentUser actor, long id, UpdateUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, DuplicateEmailException, LastAdminException;

    User patchUser(CurrentUser actor, long id, PatchUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, DuplicateEmailException, LastAdminException;

    User changeRole(CurrentUser actor, long id, Role newRole) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, LastAdminException;

    void changePassword(CurrentUser actor, long id, ChangePasswordRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidCurrentPasswordException, WeakPasswordException;

    void deleteUser(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, LastAdminException;

    User uploadAvatar(CurrentUser actor, long id, byte[] data) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidAvatarException;

    AvatarImage getAvatar(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, AvatarNotFoundException;

    void deleteAvatar(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, AvatarNotFoundException;
}
