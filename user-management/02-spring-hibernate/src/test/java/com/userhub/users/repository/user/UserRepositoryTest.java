package com.userhub.users.repository.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;

import jakarta.validation.ConstraintViolationException;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.userhub.users.model.avatar.Avatar;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private TestEntityManager em;

    @Test
    void saveAssignsIdAndTimestamps() {
        User saved = users.saveAndFlush(user("Ann", "ann@example.com", Role.USER));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.getCreatedAt()).isNotNull().isBeforeOrEqualTo(Instant.now());
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsByEmail() {
        users.save(user("Ann", "ann@example.com", Role.USER));
        flushAndClear();

        assertThat(users.findByEmail("ann@example.com")).get().extracting(User::getName).isEqualTo("Ann");
        assertThat(users.findByEmail("nobody@example.com")).isEmpty();
        assertThat(users.existsByEmail("ann@example.com")).isTrue();
        assertThat(users.existsByEmail("nobody@example.com")).isFalse();
    }

    @Test
    void emailIsUnique() {
        users.saveAndFlush(user("Ann", "ann@example.com", Role.USER));

        assertThatThrownBy(() -> users.saveAndFlush(user("Other Ann", "ann@example.com", Role.USER)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void invalidUserIsRejectedBeforeTheInsert() {
        assertThatThrownBy(() -> users.saveAndFlush(user("  ", "ann@example.com", Role.USER)))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("name is required");
        // the session is unusable after an exception
        em.clear();
        assertThat(users.count()).isZero();
    }

    @Test
    void invalidChangeIsRejectedBeforeTheUpdate() {
        long id = users.saveAndFlush(user("Ann", "ann@example.com", Role.USER)).getId();
        flushAndClear();

        User loaded = users.findById(id).orElseThrow();
        loaded.updateProfile("Ann", "not-an-email");

        assertThatThrownBy(this::flushAndClear)
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("email must look like name@example.com");
    }

    @Test
    void changesToAManagedEntityAreSavedWithoutCallingSave() {
        long id = users.save(user("Ann", "ann@example.com", Role.USER)).getId();
        flushAndClear();

        User loaded = users.findById(id).orElseThrow();
        loaded.updateProfile("Ann Smith", "ann.smith@example.com");
        loaded.setActive(false);
        flushAndClear();                     // dirty checking

        User reloaded = users.findById(id).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("Ann Smith");
        assertThat(reloaded.getEmail()).isEqualTo("ann.smith@example.com");
        assertThat(reloaded.isActive()).isFalse();
        assertThat(reloaded.getUpdatedAt()).isAfterOrEqualTo(reloaded.getCreatedAt());
    }

    @Test
    void locksOnlyActiveAdminsInIdOrder() {
        users.save(user("Admin 1", "a1@example.com", Role.ADMIN));
        User inactiveAdmin = user("Admin 2", "a2@example.com", Role.ADMIN);
        inactiveAdmin.setActive(false);
        users.save(inactiveAdmin);
        users.save(user("Bob", "bob@example.com", Role.USER));

        users.save(user("Admin 3", "a3@example.com", Role.ADMIN));

        assertThat(names(users.findByRoleAndActiveTrueOrderByIdAsc(Role.ADMIN))).containsExactly("Admin 1", "Admin 3");
    }

    @Test
    void versionGoesUpOnEveryUpdate() {
        long id = users.saveAndFlush(user("Ann", "ann@example.com", Role.USER)).getId();
        flushAndClear();
        User loaded = users.findById(id).orElseThrow();
        long before = (long) org.springframework.test.util.ReflectionTestUtils.getField(loaded, "version");

        loaded.setActive(false);
        flushAndClear();

        User reloaded = users.findById(id).orElseThrow();
        assertThat((long) org.springframework.test.util.ReflectionTestUtils.getField(reloaded, "version"))
                .isEqualTo(before + 1);
    }

    @Test
    void searchFiltersByRoleAndActiveAndOrdersById() {
        User admin = users.save(user("Admin", "admin@example.com", Role.ADMIN));
        User ann = users.save(user("Ann", "ann@example.com", Role.USER));
        User bob = user("Bob", "bob@example.com", Role.USER);
        bob.setActive(false);
        users.save(bob);
        flushAndClear();

        assertThat(names(users.search(null, null))).containsExactly("Admin", "Ann", "Bob");
        assertThat(names(users.search(Role.USER, null))).containsExactly("Ann", "Bob");
        assertThat(names(users.search(null, false))).containsExactly("Bob");
        assertThat(names(users.search(Role.USER, true))).containsExactly("Ann");
        assertThat(admin.getId()).isLessThan(ann.getId());
    }

    @Test
    void avatarIsLazyByIdButFetchedBySearch() {
        Avatar avatar = em.persist(new Avatar(ImageType.PNG, 123, Instant.now()));
        User ann = user("Ann", "ann@example.com", Role.USER);
        ann.setAvatar(avatar);
        long id = users.save(ann).getId();
        flushAndClear();

        // lazy proxy, not loaded yet
        assertThat(Hibernate.isInitialized(users.findById(id).orElseThrow().getAvatar())).isFalse();
        em.clear();

        // fetched in the same query
        User listed = users.search(null, null).getFirst();
        assertThat(Hibernate.isInitialized(listed.getAvatar())).isTrue();
        assertThat(listed.getAvatar().getType()).isEqualTo(ImageType.PNG);
        assertThat(listed.getAvatar().getSizeBytes()).isEqualTo(123);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private static User user(String name, String email, Role role) {
        return new User(name, email, "hash-not-checked-here", role);
    }

    private static List<String> names(List<User> list) {
        return list.stream().map(User::getName).toList();
    }
}
