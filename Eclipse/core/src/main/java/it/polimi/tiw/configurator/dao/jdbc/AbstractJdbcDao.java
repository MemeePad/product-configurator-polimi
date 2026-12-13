package it.polimi.tiw.configurator.dao.jdbc;

import java.sql.Connection;
import java.util.Objects;

abstract class AbstractJdbcDao {
    protected final Connection connection;

    protected AbstractJdbcDao(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection must not be null");
    }
}
