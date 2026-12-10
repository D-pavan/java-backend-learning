package com.userhub.users.database.schema;

import com.userhub.users.support.database.H2Database;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SchemaInitializerTest {

    @Test
    void splitsStatementsAndDropsComments() {
        assertEquals(List.of("CREATE TABLE a (x INT)", "CREATE TABLE b (y INT)"),
                SchemaInitializer.statements("-- comment\nCREATE TABLE a (x INT);\n\n-- another\nCREATE TABLE b (y INT);\n"));
    }

    @Test
    void runningTwiceIsSafe() {
        DataSource dataSource = H2Database.create();
        assertDoesNotThrow(() -> SchemaInitializer.run(dataSource));
    }
}
