package com.userhub.users.security.context;

import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.model.user.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityContextTest {

    private static final CurrentUser ANN = new CurrentUser(1, "ann@example.com", Role.USER);

    @AfterEach
    void clear() {
        SecurityContext.clear();
    }

    @Test
    void emptyUntilSetAndAfterClear() throws Exception {
        assertTrue(SecurityContext.get().isEmpty());
        assertThrows(NotAuthenticatedException.class, SecurityContext::require);

        SecurityContext.set(ANN);
        assertEquals(Optional.of(ANN), SecurityContext.get());
        assertEquals(ANN, SecurityContext.require());

        SecurityContext.clear();
        assertTrue(SecurityContext.get().isEmpty());
    }

    @Test
    void eachThreadSeesOnlyItsOwnUser() throws Exception {
        SecurityContext.set(ANN);
        ExecutorService otherThread = Executors.newSingleThreadExecutor();
        try {
            Optional<CurrentUser> seenThere = CompletableFuture
                    .supplyAsync(SecurityContext::get, otherThread)
                    .get();

            assertTrue(seenThere.isEmpty());
            assertEquals(Optional.of(ANN), SecurityContext.get());
        } finally {
            otherThread.shutdownNow();
        }
    }

    @Test
    void nullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SecurityContext.set(null));
    }
}
