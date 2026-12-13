package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.DataAccessException;
import it.polimi.tiw.configurator.dao.UserDao;
import it.polimi.tiw.configurator.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class JdbcUserDao extends AbstractJdbcDao implements UserDao {
    public JdbcUserDao(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<User> findById(long id) {
        String sql = "SELECT id, username, password_hash, first_name, last_name, city, address, birth_date, role, created_at FROM app_user WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.mapUser(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by id", e);
        }
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, first_name, last_name, city, address, birth_date, role, created_at FROM app_user WHERE username = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.mapUser(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by username", e);
        }
    }

    @Override
    public long create(User user) {
        String sql = "INSERT INTO app_user(username, password_hash, first_name, last_name, city, address, birth_date, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getFirstName() == null ? "" : user.getFirstName());
            ps.setString(4, user.getLastName() == null ? "" : user.getLastName());
            ps.setString(5, user.getCity() == null ? "" : user.getCity());
            ps.setString(6, user.getAddress() == null ? "" : user.getAddress());
            ps.setDate(7, java.sql.Date.valueOf(user.getBirthDate()));
            ps.setString(8, user.getRole().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new DataAccessException("Failed to read generated key for user");
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create user", e);
        }
    }
}
