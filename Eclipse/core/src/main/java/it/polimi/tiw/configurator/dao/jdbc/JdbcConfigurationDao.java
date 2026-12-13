package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.ConfigurationDao;
import it.polimi.tiw.configurator.dao.DataAccessException;
import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcConfigurationDao extends AbstractJdbcDao implements ConfigurationDao {
    public JdbcConfigurationDao(Connection connection) {
        super(connection);
    }

    @Override
    public long create(Configuration configuration) {
        String sql = "INSERT INTO configuration(client_user_id, name, root_product_code) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, configuration.getClientUserId());
            ps.setString(2, configuration.getName());
            ps.setString(3, configuration.getRootProductCode());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new DataAccessException("Failed to read generated key for configuration");
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create configuration", e);
        }
    }

    @Override
    public void addItem(ConfigurationItem item) {
        String sql = """
                INSERT INTO configuration_item(configuration_id, simple_product_code, selected_sku_code, selected_price)
                VALUES (?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, item.getConfigurationId());
            ps.setString(2, item.getSimpleProductCode());
            ps.setString(3, item.getSelectedSkuCode());
            ps.setBigDecimal(4, item.getSelectedPrice());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to add configuration item", e);
        }
    }

    @Override
    public List<Configuration> findByClientUserId(long clientUserId) {
        String sql = "SELECT id, client_user_id, name, root_product_code, created_at, updated_at FROM configuration WHERE client_user_id = ? ORDER BY created_at DESC, id DESC";
        List<Configuration> configurations = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, clientUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    configurations.add(RowMappers.mapConfiguration(rs));
                }
            }
            return configurations;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list configurations by client", e);
        }
    }

    @Override
    public Optional<Configuration> findById(long configurationId) {
        String sql = "SELECT id, client_user_id, name, root_product_code, created_at, updated_at FROM configuration WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, configurationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.mapConfiguration(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find configuration by id", e);
        }
    }

    @Override
    public List<ConfigurationItem> findItemsByConfigurationId(long configurationId) {
        String sql = """
                SELECT configuration_id, simple_product_code, selected_sku_code, selected_price
                FROM configuration_item
                WHERE configuration_id = ?
                ORDER BY simple_product_code
                """;
        List<ConfigurationItem> items = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, configurationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(RowMappers.mapConfigurationItem(rs));
                }
            }
            return items;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list configuration items", e);
        }
    }

    @Override
    public void deleteItemsByConfigurationId(long configurationId) {
        String sql = "DELETE FROM configuration_item WHERE configuration_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, configurationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete configuration items", e);
        }
    }

    @Override
    public void updateName(long configurationId, String name) {
        String sql = "UPDATE configuration SET name = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setLong(2, configurationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update configuration name", e);
        }
    }

    @Override
    public void touchUpdatedAt(long configurationId) {
        String sql = "UPDATE configuration SET updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, configurationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update configuration timestamp", e);
        }
    }

    @Override
    public void deleteById(long configurationId) {
        String sql = "DELETE FROM configuration WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, configurationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete configuration", e);
        }
    }
}
