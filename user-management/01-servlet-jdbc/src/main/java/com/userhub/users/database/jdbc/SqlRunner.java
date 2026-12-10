package com.userhub.users.database.jdbc;

import com.userhub.users.exception.data.DataAccessException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlRunner {

    private final DataSource dataSource;

    public SqlRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> List<T> query(String sql, StatementBinder binder, RowMapper<T> mapper) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(mapper.map(rows));
                }
                return result;
            }
        } catch (SQLException e) {
            throw failed(sql, e);
        }
    }

    public <T> Optional<T> queryOne(String sql, StatementBinder binder, RowMapper<T> mapper) {
        return query(sql, binder, mapper).stream().findFirst();
    }

    public long queryLong(String sql, StatementBinder binder) {
        return queryOne(sql, binder, row -> row.getLong(1)).orElse(0L);
    }

    public int update(String sql, StatementBinder binder) {
        try {
            return updateChecked(sql, binder);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw failed(sql, e);
        }
    }

    public int updateChecked(String sql, StatementBinder binder) throws SQLIntegrityConstraintViolationException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw e;
        } catch (SQLException e) {
            throw failed(sql, e);
        }
    }

    public long insertReturningId(String sql, StatementBinder binder) throws SQLIntegrityConstraintViolationException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(statement);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated id returned");
                }
                return keys.getLong(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw e;
        } catch (SQLException e) {
            throw failed(sql, e);
        }
    }

    private static DataAccessException failed(String sql, SQLException e) {
        return new DataAccessException("SQL failed [" + e.getSQLState() + "]: " + sql, e);
    }
}
