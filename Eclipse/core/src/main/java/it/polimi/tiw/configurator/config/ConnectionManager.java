package it.polimi.tiw.configurator.config;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConnectionManager {
    private static final String JNDI_DATASOURCE_NAME = "java:comp/env/jdbc/tiwConfigurator";
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/tiw_configurator?serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "root";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC driver not found", e);
        }
    }

    private ConnectionManager() {
    }

    public static Connection getConnection() throws SQLException {
        Connection jndiConnection = tryJndiConnection();
        if (jndiConnection != null) {
            return jndiConnection;
        }

        String url = envOrDefault("DB_URL", DEFAULT_URL);
        String user = envOrDefault("DB_USER", DEFAULT_USER);
        String password = envOrDefault("DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static Connection tryJndiConnection() throws SQLException {
        try {
            InitialContext context = new InitialContext();
            Object lookupResult = context.lookup(JNDI_DATASOURCE_NAME);
            if (lookupResult instanceof DataSource dataSource) {
                return dataSource.getConnection();
            }
            return null;
        } catch (NamingException ignored) {
            return null;
        }
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
