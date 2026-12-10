package com.userhub.users.util.json;

import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.userhub.users.service.health.HealthStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonUtilTest {

    record Sample(String name) {
    }

    @Test
    void writesRecordsWithIsoDates() throws Exception {
        HealthStatus status = new HealthStatus("UP", "app", "dev", Instant.parse("2026-12-07T10:00:00Z"), 5, 2);

        String json = JsonUtil.mapper().writeValueAsString(status);

        assertEquals("{\"status\":\"UP\",\"app\":\"app\",\"profile\":\"dev\","
                + "\"startedAt\":\"2026-12-07T10:00:00Z\",\"uptimeSeconds\":5,\"users\":2}", json);
    }

    @Test
    void rejectsUnknownFields() {
        assertThrows(UnrecognizedPropertyException.class,
                () -> JsonUtil.mapper().readValue("{\"name\":\"a\",\"nmae\":\"typo\"}", Sample.class));
    }

    @Test
    void isASingleton() {
        assertSame(JsonUtil.mapper(), JsonUtil.mapper());
    }
}
