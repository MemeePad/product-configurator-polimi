package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.ConfigurationDao;
import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.dao.ProductStructureDao;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.UserDao;

import java.sql.Connection;

public class JdbcDaoFactory {
    private final Connection connection;

    public JdbcDaoFactory(Connection connection) {
        this.connection = connection;
    }

    public UserDao userDao() {
        return new JdbcUserDao(connection);
    }

    public SkuDao skuDao() {
        return new JdbcSkuDao(connection);
    }

    public ProductDao productDao() {
        return new JdbcProductDao(connection);
    }

    public ProductStructureDao productStructureDao() {
        return new JdbcProductStructureDao(connection);
    }

    public ConfigurationDao configurationDao() {
        return new JdbcConfigurationDao(connection);
    }
}
