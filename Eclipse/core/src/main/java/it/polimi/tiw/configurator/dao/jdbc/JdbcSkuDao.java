package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.DataAccessException;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.model.Sku;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcSkuDao extends AbstractJdbcDao implements SkuDao {
    public JdbcSkuDao(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<Sku> findByCode(String code) {
        String sql = "SELECT code, name, photo, technical_description, price FROM sku WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.mapSku(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find sku by code", e);
        }
    }

    @Override
    public List<Sku> findAll() {
        String sql = "SELECT code, name, photo, technical_description, price FROM sku ORDER BY code";
        List<Sku> skus = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                skus.add(RowMappers.mapSku(rs));
            }
            return skus;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list skus", e);
        }
    }

    @Override
    public List<Sku> findByProductCode(String productCode) {
        String sql = """
                SELECT s.code, s.name, s.photo, s.technical_description, s.price
                FROM sku s
                JOIN product_sku ps ON ps.sku_code = s.code
                WHERE ps.product_code = ?
                ORDER BY s.code
                """;
        List<Sku> skus = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, productCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    skus.add(RowMappers.mapSku(rs));
                }
            }
            return skus;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list skus by product", e);
        }
    }

    @Override
    public void create(Sku sku) {
        String sql = "INSERT INTO sku(code, name, photo, technical_description, price) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, sku.getCode());
            ps.setString(2, sku.getName());
            ps.setString(3, sku.getPhoto());
            ps.setString(4, sku.getTechnicalDescription());
            ps.setBigDecimal(5, sku.getPrice());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create sku", e);
        }
    }

    @Override
    public void update(Sku sku) {
        String sql = "UPDATE sku SET name = ?, photo = ?, technical_description = ?, price = ? WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, sku.getName());
            ps.setString(2, sku.getPhoto());
            ps.setString(3, sku.getTechnicalDescription());
            ps.setBigDecimal(4, sku.getPrice());
            ps.setString(5, sku.getCode());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update sku", e);
        }
    }

    @Override
    public void deleteByCode(String code) {
        String sql = "DELETE FROM sku WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete sku", e);
        }
    }
}
