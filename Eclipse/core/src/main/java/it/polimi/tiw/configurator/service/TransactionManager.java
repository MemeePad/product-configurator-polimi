package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.config.ConnectionManager;

import java.sql.Connection;
import java.sql.SQLException;

public final class TransactionManager {
    private TransactionManager() {
    }

    public static <T> T inTransaction(TxWork<T> work) {
        try (Connection connection = ConnectionManager.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new ServiceException("Transaction failed", e);
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new ServiceException("Cannot open database transaction", e);
        }
    }
}
