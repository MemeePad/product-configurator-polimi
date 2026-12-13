package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.DataAccessException;
import it.polimi.tiw.configurator.dao.ProductStructureDao;
import it.polimi.tiw.configurator.model.ProductChildLink;
import it.polimi.tiw.configurator.model.ProductSkuLink;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcProductStructureDao extends AbstractJdbcDao implements ProductStructureDao {
    public JdbcProductStructureDao(Connection connection) {
        super(connection);
    }

    @Override
    public void addSkuToProduct(String productCode, String skuCode) {
        String sql = "INSERT INTO product_sku(product_code, sku_code) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, productCode);
            ps.setString(2, skuCode);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to add sku to product", e);
        }
    }

    @Override
    public void removeSkuFromProduct(String productCode, String skuCode) {
        String sql = "DELETE FROM product_sku WHERE product_code = ? AND sku_code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, productCode);
            ps.setString(2, skuCode);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to remove sku from product", e);
        }
    }

    @Override
    public List<ProductSkuLink> findSkuLinksByProduct(String productCode) {
        String sql = "SELECT product_code, sku_code FROM product_sku WHERE product_code = ? ORDER BY sku_code";
        List<ProductSkuLink> links = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, productCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    links.add(RowMappers.mapProductSkuLink(rs));
                }
            }
            return links;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list sku links by product", e);
        }
    }

    @Override
    public void addChild(String parentProductCode, String childProductCode) {
        String sql = "INSERT INTO product_child(parent_product_code, child_product_code) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, parentProductCode);
            ps.setString(2, childProductCode);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to add product child", e);
        }
    }

    @Override
    public void removeChild(String childProductCode) {
        String sql = "DELETE FROM product_child WHERE child_product_code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, childProductCode);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to remove product child", e);
        }
    }

    @Override
    public List<ProductChildLink> findChildren(String parentProductCode) {
        String sql = "SELECT parent_product_code, child_product_code FROM product_child WHERE parent_product_code = ? ORDER BY child_product_code";
        List<ProductChildLink> links = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, parentProductCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    links.add(RowMappers.mapProductChildLink(rs));
                }
            }
            return links;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list children by parent", e);
        }
    }

    @Override
    public Optional<String> findParent(String childProductCode) {
        String sql = "SELECT parent_product_code FROM product_child WHERE child_product_code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, childProductCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString("parent_product_code")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find parent product", e);
        }
    }
}
