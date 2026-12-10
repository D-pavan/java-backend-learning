package com.userhub.users.database.datasource;

import com.userhub.users.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DataSourceFactory {

    private static final Logger log = LoggerFactory.getLogger(DataSourceFactory.class);

    private DataSourceFactory() {
    }

    public static HikariDataSource create(AppConfig config) {
        HikariConfig hikari = new HikariConfig();
        String url = config.require("db.url");
        hikari.setJdbcUrl(url);
        // Tomcat registers JDBC drivers before WEB-INF/lib is loaded, so DriverManager alone can't find MySQL's.
        config.find("db.driver-class-name").ifPresent(hikari::setDriverClassName);
        hikari.setUsername(config.require("db.username"));
        hikari.setPassword(config.require("db.password"));
        hikari.setMaximumPoolSize(config.getInt("db.pool.max-size", 10));
        hikari.setPoolName("users-db");
        hikari.setConnectionTimeout(5_000);

        log.info("Connecting to {} as {} (pool max {})",
                withoutParameters(url), hikari.getUsername(), hikari.getMaximumPoolSize());
        try {
            return new HikariDataSource(hikari);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Cannot connect to the database at " + withoutParameters(url)
                    + ": check DB_URL, DB_USERNAME, DB_PASSWORD and that MySQL is running", e);
        }
    }

    private static String withoutParameters(String url) {
        int question = url.indexOf('?');
        return question < 0 ? url : url.substring(0, question);
    }
}
