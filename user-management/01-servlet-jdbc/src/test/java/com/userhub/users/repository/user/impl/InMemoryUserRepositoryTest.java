package com.userhub.users.repository.user.impl;

import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryUserRepositoryTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");

    private MutableClock clock;
    private UserRepository repository;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(T0);
        repository = new InMemoryUserRepository(clock);
    }

    private static User newUser(String email, Role role) {
        return User.builder().name("Name").email(email).passwordHash("hash").role(role).build();
    }

    @Test
    void insertAssignsIdsAndTimestamps() throws Exception {
        User first = repository.insert(newUser("a@example.com", Role.USER));
        User second = repository.insert(newUser("b@example.com", Role.USER));

        assertEquals(1L, first.getId());
        assertEquals(2L, second.getId());
        assertEquals(T0, first.getCreatedAt());
        assertEquals(T0, first.getUpdatedAt());
        assertEquals(first, repository.findById(1L).orElseThrow());
    }

    @Test
    void updateKeepsCreatedAtAndSetsUpdatedAt() throws Exception {
        User saved = repository.insert(newUser("a@example.com", Role.USER));
        clock.set(T0.plusSeconds(60));

        User updated = repository.update(saved.toBuilder().name("New").createdAt(Instant.EPOCH).build());

        assertEquals("New", repository.findById(saved.getId()).orElseThrow().getName());
        assertEquals(T0, updated.getCreatedAt());
        assertEquals(T0.plusSeconds(60), updated.getUpdatedAt());
        assertEquals(1, repository.count());
    }

    @Test
    void emailIsUniqueIgnoringCase() throws Exception {
        repository.insert(newUser("ann@example.com", Role.USER));

        assertThrows(DuplicateEmailException.class, () -> repository.insert(newUser("ANN@Example.com ", Role.USER)));
        assertTrue(repository.existsByEmail("Ann@EXAMPLE.com"));
        assertEquals("ann@example.com", repository.findByEmail("ANN@example.COM").orElseThrow().getEmail());
    }

    @Test
    void changingEmailMovesTheIndex() throws Exception {
        User ann = repository.insert(newUser("ann@example.com", Role.USER));
        User bob = repository.insert(newUser("bob@example.com", Role.USER));

        repository.update(ann.toBuilder().email("ann.new@example.com").build());

        assertFalse(repository.existsByEmail("ann@example.com"));
        assertEquals(ann, repository.findByEmail("ann.new@example.com").orElseThrow());
        assertThrows(DuplicateEmailException.class,
                () -> repository.update(bob.toBuilder().email("ann.new@example.com").build()));
        repository.update(bob.toBuilder().email("ann@example.com").build());
    }

    @Test
    void updatingAMissingUserFails() throws Exception {
        User ghost = newUser("ghost@example.com", Role.USER).toBuilder().id(99L).build();

        assertThrows(UserNotFoundException.class, () -> repository.update(ghost));
    }

    @Test
    void insertAndUpdateRejectTheWrongKindOfUser() {
        User withId = newUser("a@example.com", Role.USER).toBuilder().id(5L).build();

        assertThrows(IllegalArgumentException.class, () -> repository.insert(withId));
        assertThrows(IllegalArgumentException.class, () -> repository.update(newUser("a@example.com", Role.USER)));
    }

    @Test
    void deleteRemovesUserAndFreesEmail() throws Exception {
        User ann = repository.insert(newUser("ann@example.com", Role.USER));

        repository.deleteById(ann.getId());

        assertThrows(UserNotFoundException.class, () -> repository.deleteById(ann.getId()));
        assertTrue(repository.findById(ann.getId()).isEmpty());
        assertFalse(repository.existsByEmail("ann@example.com"));
    }

    @Test
    void getByIdReturnsTheUserOrThrows() throws Exception {
        User ann = repository.insert(newUser("ann@example.com", Role.USER));

        assertEquals(ann, repository.getById(ann.getId()));
        UserNotFoundException e = assertThrows(UserNotFoundException.class, () -> repository.getById(42));
        assertEquals("USER_NOT_FOUND", e.getCode());
        assertEquals("No user with id 42", e.getMessage());
    }

    @Test
    void findAllIsOrderedByIdAndCountsByRole() throws Exception {
        repository.insert(newUser("c@example.com", Role.ADMIN));
        repository.insert(newUser("a@example.com", Role.USER));
        repository.insert(newUser("b@example.com", Role.USER));

        assertEquals(List.of(1L, 2L, 3L), repository.findAll().stream().map(User::getId).toList());
        assertThrows(UnsupportedOperationException.class, () -> repository.findAll().clear());
        assertEquals(1, repository.countByRole(Role.ADMIN));
        assertEquals(2, repository.countByRole(Role.USER));
    }

    @Test
    void concurrentInsertsGetUniqueIdsAndOnlyOneWinsAnEmail() throws Exception {
        int threads = 16;
        int perThread = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<List<Long>>> results = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                int thread = t;
                Callable<List<Long>> task = () -> {
                    start.await();
                    List<Long> ids = new ArrayList<>();
                    for (int i = 0; i < perThread; i++) {
                        ids.add(repository.insert(newUser("user-" + thread + "-" + i + "@example.com", Role.USER)).getId());
                    }
                    try {
                        ids.add(repository.insert(newUser("shared@example.com", Role.USER)).getId());
                    } catch (DuplicateEmailException expected) {
                    }
                    return ids;
                };
                results.add(pool.submit(task));
            }
            start.countDown();

            Set<Long> allIds = new HashSet<>();
            int total = 0;
            for (Future<List<Long>> result : results) {
                List<Long> ids = result.get();
                total += ids.size();
                allIds.addAll(ids);
            }

            int expected = threads * perThread + 1;
            assertEquals(expected, total);
            assertEquals(expected, allIds.size());
            assertEquals(expected, repository.count());
            assertTrue(repository.existsByEmail("shared@example.com"));
        } finally {
            pool.shutdownNow();
        }
    }

    private static final class MutableClock extends Clock {
        private volatile Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void set(Instant now) {
            this.now = now;
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
