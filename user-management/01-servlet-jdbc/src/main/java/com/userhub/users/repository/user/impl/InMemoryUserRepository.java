package com.userhub.users.repository.user.impl;

import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryUserRepository implements UserRepository {

    private static final Logger log = LoggerFactory.getLogger(InMemoryUserRepository.class);

    private final Map<Long, User> usersById = new ConcurrentHashMap<>();
    private final Map<String, Long> idsByEmail = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final Object writeLock = new Object();
    private final Clock clock;

    public InMemoryUserRepository(Clock clock) {
        this.clock = clock;
    }

    @Override
    public User insert(User user) throws DuplicateEmailException {
        if (user.getId() != null) {
            throw new IllegalArgumentException("insert() needs a user without id, got " + user.getId());
        }
        synchronized (writeLock) {
            return doInsert(user);
        }
    }

    @Override
    public User update(User user) throws DuplicateEmailException, UserNotFoundException {
        if (user.getId() == null) {
            throw new IllegalArgumentException("update() needs a user with an id");
        }
        synchronized (writeLock) {
            return doUpdate(user);
        }
    }

    private User doInsert(User user) throws DuplicateEmailException {
        String emailKey = emailKey(user.getEmail());
        if (idsByEmail.containsKey(emailKey)) {
            throw new DuplicateEmailException(user.getEmail());
        }
        Instant now = clock.instant();
        User stored = user.toBuilder().id(nextId.getAndIncrement()).createdAt(now).updatedAt(now).build();
        usersById.put(stored.getId(), stored);
        idsByEmail.put(emailKey, stored.getId());
        log.debug("Inserted {}", stored);
        return stored;
    }

    private User doUpdate(User user) throws DuplicateEmailException, UserNotFoundException {
        User existing = usersById.get(user.getId());
        if (existing == null) {
            throw new UserNotFoundException(user.getId());
        }
        String oldKey = emailKey(existing.getEmail());
        String newKey = emailKey(user.getEmail());
        Long owner = idsByEmail.get(newKey);
        if (owner != null && !owner.equals(user.getId())) {
            throw new DuplicateEmailException(user.getEmail());
        }
        User stored = user.toBuilder().createdAt(existing.getCreatedAt()).updatedAt(clock.instant()).build();
        usersById.put(stored.getId(), stored);
        if (!oldKey.equals(newKey)) {
            idsByEmail.remove(oldKey);
            idsByEmail.put(newKey, stored.getId());
        }
        log.debug("Updated {}", stored);
        return stored;
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(usersById.get(id));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        Long id = idsByEmail.get(emailKey(email));
        return id == null ? Optional.empty() : findById(id);
    }

    @Override
    public List<User> findAll() {
        return usersById.values().stream()
                .sorted(Comparator.comparing(User::getId))
                .toList();
    }

    @Override
    public boolean existsByEmail(String email) {
        return idsByEmail.containsKey(emailKey(email));
    }

    @Override
    public void deleteById(long id) throws UserNotFoundException {
        synchronized (writeLock) {
            User removed = usersById.remove(id);
            if (removed == null) {
                throw new UserNotFoundException(id);
            }
            idsByEmail.remove(emailKey(removed.getEmail()));
            log.debug("Deleted {}", removed);
        }
    }

    @Override
    public long count() {
        return usersById.size();
    }

    @Override
    public long countByRole(Role role) {
        return usersById.values().stream().filter(u -> u.getRole() == role).count();
    }

    private static String emailKey(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
