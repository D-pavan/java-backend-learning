package com.userhub.users.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.context.CurrentUser;

@SpringBootTest
class UserServiceConcurrencyTest {

    @Autowired
    private UserService service;

    @Autowired
    private UserRepository users;

    @Autowired
    private PlatformTransactionManager txManager;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        users.deleteAll();
        SecurityContextHolder.clearContext();
    }

    /** A saves a stale copy after B committed: refused. */
    @Test
    void staleUpdateIsRejectedInsteadOfOverwriting() {
        long id = users.save(new User("Ann", "ann@example.com", "hash", Role.USER)).getId();
        TransactionTemplate requestA = new TransactionTemplate(txManager);
        TransactionTemplate requestB = new TransactionTemplate(txManager);
        requestB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);   // its own connection

        requestA.executeWithoutResult(a -> {
            User stale = users.findById(id).orElseThrow();

            requestB.executeWithoutResult(b -> users.findById(id).orElseThrow().updateProfile("Ann B", "b@example.com"));

            stale.updateProfile("Ann A", "a@example.com");
            assertThatThrownBy(() -> users.saveAndFlush(stale))
                    .isInstanceOf(ObjectOptimisticLockingFailureException.class);
            a.setRollbackOnly();
        });

        assertThat(users.findById(id).orElseThrow().getName()).isEqualTo("Ann B");
    }

    @Test
    void twoAdminsDemotedAtOnceLeaveOneAdmin() throws Exception {
        User admin1 = users.save(new User("Admin 1", "a1@example.com", "hash", Role.ADMIN));
        User admin2 = users.save(new User("Admin 2", "a2@example.com", "hash", Role.ADMIN));
        long first = admin1.getId();
        long second = admin2.getId();
        CountDownLatch firstHoldsTheLock = new CountDownLatch(1);

        CompletableFuture<Void> requestA = CompletableFuture.runAsync(() ->
                new TransactionTemplate(txManager).executeWithoutResult(tx -> {
                    loginAs(admin2);
                    service.changeRole(CurrentUser.from(admin2), first, Role.USER);   // lock stays held
                    firstHoldsTheLock.countDown();
                    sleep(300);                              // B arrives meanwhile
                    SecurityContextHolder.clearContext();
                }));

        assertThat(firstHoldsTheLock.await(5, TimeUnit.SECONDS)).isTrue();
        loginAs(admin1);
        assertThatThrownBy(() -> service.changeRole(CurrentUser.from(admin1), second, Role.USER))
                .isInstanceOf(LastAdminException.class);
        requestA.get(5, TimeUnit.SECONDS);

        assertThat(users.findById(first).orElseThrow().getRole()).isEqualTo(Role.USER);
        assertThat(users.findById(second).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    private static void loginAs(User user) {
        CurrentUser current = CurrentUser.from(user);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(current, null, current.getAuthorities()));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
