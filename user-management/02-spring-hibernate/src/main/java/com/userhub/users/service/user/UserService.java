package com.userhub.users.service.user;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authorization.method.HandleAuthorizationDenied;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userhub.users.aop.logging.LogEvent;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.request.ChangePasswordRequest;
import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.dto.user.request.UpdateUserRequest;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidCurrentPasswordException;
import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.mapper.user.UserMapper;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.access.DeniedMessage;
import com.userhub.users.security.access.DeniedMessageHandler;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.validation.password.PasswordPolicy;

/** User use cases. Access rules are on each method; concurrent admin changes are guarded by a row lock. */
@Service
@Transactional
@HandleAuthorizationDenied(handlerClass = DeniedMessageHandler.class)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
    }

    @Transactional(readOnly = true)
    public long countUsers() {
        return userRepository.count();
    }

    @Transactional(readOnly = true)
    public Optional<UserResponse> findActiveUser(long id) {
        return userRepository.findById(id).filter(User::isActive).map(UserMapper::toResponse);
    }

    @LogEvent("Registered user #{#result.email} (id #{#result.id})")
    public UserResponse register(RegisterRequest request) {
        User user = create(request.name(), request.email(), request.password(), Role.USER);
        return UserMapper.toResponse(user);
    }

    /** Values come from config, not a request, so only the entity's validation checks them. */
    @LogEvent("Created initial admin #{#result.email} (id #{#result.id})")
    public UserResponse createInitialAdmin(String name, String email, String rawPassword) {
        if (userRepository.count() > 0) {
            throw new IllegalStateException("The initial admin can only be created when there are no users");
        }
        User admin = create(name, email, rawPassword, Role.ADMIN);
        return UserMapper.toResponse(admin);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeniedMessage("Only an ADMIN can list users")
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role role, Boolean active) {
        return UserMapper.toResponses(userRepository.search(role, active));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only view your own account")
    @Transactional(readOnly = true)
    public UserResponse getUser(long id) {
        return UserMapper.toResponse(find(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeniedMessage("Only an ADMIN can create users")
    @LogEvent("Created user #{#result.email} (id #{#result.id}, #{#result.role}) by #{#caller?.id}")
    public UserResponse createUser(CreateUserRequest request) {
        Role role = request.role() == null ? Role.USER : request.role();
        User user = create(request.name(), request.email(), request.password(), role);
        return UserMapper.toResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only update your own account")
    public UserResponse replaceUser(CurrentUser actor, long id, UpdateUserRequest request) {
        User user = find(id);
        return UserMapper.toResponse(applyProfile(actor, user, request.name(), request.email(), request.active()));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only update your own account")
    public UserResponse patchUser(CurrentUser actor, long id, PatchUserRequest request) {
        User user = find(id);
        return UserMapper.toResponse(applyProfile(actor, user,
                request.name() != null ? request.name() : user.getName(),
                request.email() != null ? request.email() : user.getEmail(),
                request.active() != null ? request.active() : user.isActive()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeniedMessage("Only an ADMIN can change roles")
    @LogEvent("Changed role of user #{#id} to #{#newRole} by #{#actor.id}")
    public UserResponse changeRole(CurrentUser actor, long id, Role newRole) {
        if (actor.isSelf(id)) {
            throw new AccessDeniedException("You cannot change your own role");
        }
        User user = find(id);
        if (user.getRole() != newRole) {
            requireActiveAdminRemains(user, newRole == Role.ADMIN && user.isActive());
            user.changeRole(newRole);
        }
        return UserMapper.toResponse(user);
    }

    @PreAuthorize("#id == principal.id")
    @DeniedMessage("You can only change your own password")
    @LogEvent("User #{#id} changed their password")
    public void changePassword(long id, ChangePasswordRequest request) {
        User user = find(id);
        if (request.currentPassword() == null
                || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        passwordPolicy.check(request.newPassword());
        if (request.newPassword().equals(request.currentPassword())) {
            throw new WeakPasswordException(List.of("new password must differ from the current one"));
        }
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeniedMessage("Only an ADMIN can delete users")
    @LogEvent("Deleted user #{#id} by #{#actor.id}")
    public void deleteUser(CurrentUser actor, long id) {
        if (actor.isSelf(id)) {
            throw new AccessDeniedException("You cannot delete your own account");
        }
        User user = find(id);
        requireActiveAdminRemains(user, false);
        userRepository.delete(user);
    }

    private User find(long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private User create(String name, String email, String rawPassword, Role role) {
        passwordPolicy.check(rawPassword);
        String normalized = normalizeEmail(email);
        if (userRepository.existsByEmail(normalized)) {
            throw new DuplicateEmailException(normalized);
        }
        User user = new User(name.strip(), normalized, passwordEncoder.encode(rawPassword), role);
        return saveChecked(user);
    }

    private User applyProfile(CurrentUser actor, User user, String name, String email, boolean active) {
        if (active != user.isActive() && !actor.isAdmin()) {
            throw new AccessDeniedException("Only an ADMIN can activate or deactivate an account");
        }
        requireActiveAdminRemains(user, user.isAdmin() && active);
        String normalized = normalizeEmail(email);
        if (!normalized.equals(user.getEmail()) && userRepository.existsByEmail(normalized)) {
            throw new DuplicateEmailException(normalized);
        }
        user.updateProfile(name.strip(), normalized);
        user.setActive(active);
        return saveChecked(user);
    }

    // Locks the active admin rows, so two admins demoting each other at once can't leave zero.
    private void requireActiveAdminRemains(User user, boolean staysActiveAdmin) {
        boolean isActiveAdmin = user.isAdmin() && user.isActive();
        if (!isActiveAdmin || staysActiveAdmin) {
            return;
        }
        long otherActiveAdmins = userRepository.findByRoleAndActiveTrueOrderByIdAsc(Role.ADMIN).stream()
                .filter(admin -> !admin.getId().equals(user.getId()))
                .count();
        if (otherActiveAdmins == 0) {
            throw new LastAdminException();
        }
    }

    // Flush now so validation and the unique email index fail here, not at commit.
    private User saveChecked(User user) {
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateEmailException(user.getEmail());
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
