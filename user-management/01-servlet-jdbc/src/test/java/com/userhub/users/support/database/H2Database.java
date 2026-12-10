package com.userhub.users.support.database;

import com.userhub.users.database.schema.SchemaInitializer;
import org.h2.jdbcx.JdbcDataSource;

import javax.sql.DataSource;
import java.util.UUID;

public final class H2Database {

    private H2Database() {
    }

    public static DataSource create() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        SchemaInitializer.run(dataSource);
        return dataSource;
    }
}
