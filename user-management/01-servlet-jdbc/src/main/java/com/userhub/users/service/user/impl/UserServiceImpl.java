package com.userhub.users.service.user.impl;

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
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.AvatarRepository;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.access.AccessPolicy;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.password.PasswordHasher;
import com.userhub.users.service.user.UserService;
import com.userhub.users.service.user.query.UserFilter;
import com.userhub.users.validation.avatar.AvatarValidator;
import com.userhub.users.validation.password.PasswordPolicyValidator;
import com.userhub.users.validation.user.UserFields;
import com.userhub.users.validation.user.UserValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final UserValidator userValidator;
    private final PasswordPolicyValidator passwordValidator;
    private final AccessPolicy accessPolicy;
    private final AvatarRepository avatarRepository;
    private final AvatarValidator avatarValidator;
    private final Clock clock;
    // Two admins demoting each other at the same time must not leave zero admins.
    private final Object adminChangeLock = new Object();
    private final String dummyHash;

    public UserServiceImpl(UserRepository userRepository, AvatarRepository avatarRepository, PasswordHasher passwordHasher,
                           UserValidator userValidator, PasswordPolicyValidator passwordValidator,
                           AvatarValidator avatarValidator, AccessPolicy accessPolicy, Clock clock) {
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
        this.passwordHasher = passwordHasher;
        this.userValidator = userValidator;
        this.passwordValidator = passwordValidator;
        this.avatarValidator = avatarValidator;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
        this.dummyHash = passwordHasher.hash("timing-equalizer-not-a-real-password");
    }

    @Override
    public long countUsers() {
        return userRepository.count();
    }

    @Override
    public User createInitialAdmin(String name, String email, String rawPassword)
            throws InvalidUserException, WeakPasswordException, DuplicateEmailException {
        if (userRepository.count() > 0) {
            throw new IllegalStateException("The initial admin can only be created in an empty store");
        }
        User admin = create(name, email, rawPassword, Role.ADMIN);
        log.info("Created initial admin {} (id {})", admin.getEmail(), admin.getId());
        return admin;
    }

    @Override
    public User register(RegisterRequest request)
            throws InvalidUserException, WeakPasswordException, DuplicateEmailException {
        User user = create(request.name(), request.email(), request.password(), Role.USER);
        log.info("Registered user {} (id {})", user.getEmail(), user.getId());
        return user;
    }

    @Override
    public Optional<User> verifyCredentials(String email, String rawPassword) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
            return Optional.empty();
        }
        Optional<User> found = userRepository.findByEmail(normalizeEmail(email));
        boolean matches = passwordHasher.matches(rawPassword, found.map(User::getPasswordHash).orElse(dummyHash));
        return found.filter(user -> matches).map(user -> rehashIfNeeded(user, rawPassword));
    }

    @Override
    public List<User> listUsers(CurrentUser actor, UserFilter filter) throws NotAuthenticatedException, AccessDeniedException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanListUsers(current);
        return userRepository.findAll().stream()
                .filter(Objects.requireNonNullElse(filter, UserFilter.none()).asPredicate())
                .toList();
    }

    @Override
    public User getUser(CurrentUser actor, long id)
            throws NotAuthenticatedException, AccessDeniedException, UserNotFoundException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanViewUser(current, id);
        return userRepository.getById(id);
    }

    @Override
    public User createUser(CurrentUser actor, CreateUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, InvalidUserException, WeakPasswordException, DuplicateEmailException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanCreateUser(current);
        Role role = Objects.requireNonNullElse(request.role(), Role.USER);
        User user = create(request.name(), request.email(), request.password(), role);
        log.info("User {} created user {} (id {}, {})", current.id(), user.getEmail(), user.getId(), role);
        return user;
    }

    @Override
    public User replaceUser(CurrentUser actor, long id, UpdateUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, DuplicateEmailException, LastAdminException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanUpdateUser(current, id, false);
        User existing = userRepository.getById(id);
        if (request.active() == null) {
            throw new InvalidUserException(List.of("active is required"));
        }
        return applyProfile(current, existing, request.name(), request.email(), request.active());
    }

    @Override
    public User patchUser(CurrentUser actor, long id, PatchUserRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, DuplicateEmailException, LastAdminException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanUpdateUser(current, id, false);
        User existing = userRepository.getById(id);
        if (request.isEmpty()) {
            throw new InvalidUserException(List.of("send at least one of name, email, active"));
        }
        return applyProfile(current, existing,
                Objects.requireNonNullElse(request.name(), existing.getName()),
                Objects.requireNonNullElse(request.email(), existing.getEmail()),
                Objects.requireNonNullElse(request.active(), existing.isActive()));
    }

    @Override
    public User changeRole(CurrentUser actor, long id, Role newRole) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidUserException, LastAdminException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanChangeRole(current, id);
        if (newRole == null) {
            throw new InvalidUserException(List.of("role is required"));
        }
        synchronized (adminChangeLock) {
            User existing = userRepository.getById(id);
            if (existing.getRole() == newRole) {
                return existing;
            }
            User changed = existing.toBuilder().role(newRole).build();
            requireActiveAdminRemains(existing, changed);
            User saved = updateSameEmail(changed);
            log.info("User {} changed role of user {}: {} → {}", current.id(), id, existing.getRole(), newRole);
            return saved;
        }
    }

    @Override
    public void changePassword(CurrentUser actor, long id, ChangePasswordRequest request) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidCurrentPasswordException, WeakPasswordException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanChangePassword(current, id);
        User existing = userRepository.getById(id);
        if (!passwordHasher.matches(request.currentPassword(), existing.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        passwordValidator.validate(request.newPassword());
        if (request.newPassword().equals(request.currentPassword())) {
            throw new WeakPasswordException(List.of("new password must differ from the current one"));
        }
        updateSameEmail(existing.toBuilder().passwordHash(passwordHasher.hash(request.newPassword())).build());
        log.info("User {} changed their password", id);
    }

    @Override
    public void deleteUser(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, LastAdminException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanDeleteUser(current, id);
        synchronized (adminChangeLock) {
            User existing = userRepository.getById(id);
            requireActiveAdminRemains(existing, null);
            userRepository.deleteById(id);
            deletePicture(existing);
            log.info("User {} deleted user {} ({})", current.id(), id, existing.getEmail());
        }
    }

    @Override
    public User uploadAvatar(CurrentUser actor, long id, byte[] data) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, InvalidAvatarException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanUpdateUser(current, id, false);
        ImageType type = avatarValidator.validate(data);
        User existing = userRepository.getById(id);

        // Save the new picture before pointing the user at it, then drop the old one.
        AvatarInfo avatar = avatarRepository.save(new AvatarImage(type, data), clock.instant());
        User updated = updateSameEmail(existing.toBuilder().avatar(avatar).build());
        deletePicture(existing);
        log.info("User {} set the profile picture of user {} ({}, {} bytes)", current.id(), id, type, data.length);
        return updated;
    }

    @Override
    public AvatarImage getAvatar(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, AvatarNotFoundException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanViewUser(current, id);
        User user = userRepository.getById(id);
        if (!user.hasAvatar()) {
            throw new AvatarNotFoundException(id);
        }
        return avatarRepository.findById(user.getAvatar().id()).orElseThrow(() -> new AvatarNotFoundException(id));
    }

    @Override
    public void deleteAvatar(CurrentUser actor, long id) throws NotAuthenticatedException,
            AccessDeniedException, UserNotFoundException, AvatarNotFoundException {
        CurrentUser current = refresh(actor);
        accessPolicy.checkCanUpdateUser(current, id, false);
        User existing = userRepository.getById(id);
        if (!existing.hasAvatar()) {
            throw new AvatarNotFoundException(id);
        }
        updateSameEmail(existing.toBuilder().avatar(null).build());
        deletePicture(existing);
        log.info("User {} removed the profile picture of user {}", current.id(), id);
    }

    private CurrentUser refresh(CurrentUser actor) throws NotAuthenticatedException {
        if (actor == null) {
            throw new NotAuthenticatedException();
        }
        return userRepository.findById(actor.id())
                .filter(User::isActive)
                .map(CurrentUser::from)
                .orElseThrow(NotAuthenticatedException::new);
    }

    private User create(String name, String email, String rawPassword, Role role)
            throws InvalidUserException, WeakPasswordException, DuplicateEmailException {
        userValidator.validate(new UserFields(name, email));
        passwordValidator.validate(rawPassword);
        return userRepository.insert(User.builder()
                .name(name.strip())
                .email(normalizeEmail(email))
                .passwordHash(passwordHasher.hash(rawPassword))
                .role(role)
                .build());
    }

    private User applyProfile(CurrentUser current, User existing, String name, String email, boolean active)
            throws AccessDeniedException, InvalidUserException, DuplicateEmailException, UserNotFoundException, LastAdminException {
        accessPolicy.checkCanUpdateUser(current, existing.getId(), active != existing.isActive());
        userValidator.validate(new UserFields(name, email));
        User changed = existing.toBuilder().name(name.strip()).email(normalizeEmail(email)).active(active).build();
        synchronized (adminChangeLock) {
            requireActiveAdminRemains(existing, changed);
            User saved = userRepository.update(changed);
            log.debug("User {} updated user {}", current.id(), saved.getId());
            return saved;
        }
    }

    private void requireActiveAdminRemains(User before, User after) throws LastAdminException {
        boolean wasActiveAdmin = before.isAdmin() && before.isActive();
        boolean staysActiveAdmin = after != null && after.isAdmin() && after.isActive();
        if (wasActiveAdmin && !staysActiveAdmin && countActiveAdmins() <= 1) {
            throw new LastAdminException();
        }
    }

    private long countActiveAdmins() {
        return userRepository.findAll().stream()
                .filter(User::isAdmin)
                .filter(User::isActive)
                .count();
    }

    private void deletePicture(User previous) {
        if (previous.hasAvatar()) {
            avatarRepository.deleteById(previous.getAvatar().id());
        }
    }

    private User updateSameEmail(User user) throws UserNotFoundException {
        try {
            return userRepository.update(user);
        } catch (DuplicateEmailException e) {
            throw new IllegalStateException("Email unchanged, cannot be a duplicate", e);
        }
    }

    private User rehashIfNeeded(User user, String rawPassword) {
        if (!passwordHasher.needsRehash(user.getPasswordHash())) {
            return user;
        }
        try {
            User upgraded = updateSameEmail(user.toBuilder().passwordHash(passwordHasher.hash(rawPassword)).build());
            log.info("Upgraded password hash of user {}", user.getId());
            return upgraded;
        } catch (UserNotFoundException e) {
            return user;
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
