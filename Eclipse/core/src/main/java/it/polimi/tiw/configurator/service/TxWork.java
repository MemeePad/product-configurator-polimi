package it.polimi.tiw.configurator.service;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface TxWork<T> {
    T execute(Connection connection) throws SQLException;
}
