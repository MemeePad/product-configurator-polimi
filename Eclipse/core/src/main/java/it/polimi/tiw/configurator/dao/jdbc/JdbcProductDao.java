package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.dao.DataAccessException;
import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.model.Product;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcProductDao extends AbstractJdbcDao implements ProductDao {
    public JdbcProductDao(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<Product> findByCode(String code) {
        String sql = "SELECT code, name, type, description, min_price, max_price FROM product WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.mapProduct(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find product by code", e);
        }
    }

    @Override
    public List<Product> findAll() {
        String sql = "SELECT code, name, type, description, min_price, max_price FROM product ORDER BY code";
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(RowMappers.mapProduct(rs));
            }
            return products;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list products", e);
        }
    }

    @Override
    public List<Product> findRootProducts() {
        String sql = """
                SELECT p.code, p.name, p.type, p.description, p.min_price, p.max_price
                FROM product p
                LEFT JOIN product_child pc ON pc.child_product_code = p.code
                WHERE pc.child_product_code IS NULL
                ORDER BY p.code
                """;
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(RowMappers.mapProduct(rs));
            }
            return products;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list root products", e);
        }
    }

    @Override
    public List<Product> findSimpleProductsInTree(String rootProductCode) {
        String sql = """
                WITH RECURSIVE tree(code) AS (
                  SELECT p.code
                  FROM product p
                  WHERE p.code = ?
                  UNION ALL
                  SELECT pc.child_product_code
                  FROM product_child pc
                  JOIN tree t ON t.code = pc.parent_product_code
                )
                SELECT p.code, p.name, p.type, p.description, p.min_price, p.max_price
                FROM product p
                JOIN tree t ON t.code = p.code
                WHERE p.type = 'SIMPLE'
                ORDER BY p.code
                """;
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, rootProductCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(RowMappers.mapProduct(rs));
                }
            }
            return products;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list simple products in tree", e);
        }
    }

    @Override
    public void create(Product product) {
        String sql = "INSERT INTO product(code, name, type, description, min_price, max_price) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, product.getCode());
            ps.setString(2, product.getName());
            ps.setString(3, product.getType().name());
            ps.setString(4, product.getDescription());
            ps.setBigDecimal(5, product.getMinPrice());
            ps.setBigDecimal(6, product.getMaxPrice());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create product", e);
        }
    }

    @Override
    public void update(Product product) {
        String sql = "UPDATE product SET name = ?, type = ?, description = ?, min_price = ?, max_price = ? WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getType().name());
            ps.setString(3, product.getDescription());
            ps.setBigDecimal(4, product.getMinPrice());
            ps.setBigDecimal(5, product.getMaxPrice());
            ps.setString(6, product.getCode());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update product", e);
        }
    }

    @Override
    public void updatePriceRange(String code, BigDecimal minPrice, BigDecimal maxPrice) {
        String sql = "UPDATE product SET min_price = ?, max_price = ? WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBigDecimal(1, minPrice);
            ps.setBigDecimal(2, maxPrice);
            ps.setString(3, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update product price range", e);
        }
    }

    @Override
    public void deleteByCode(String code) {
        String sql = "DELETE FROM product WHERE code = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            int deletedRows = ps.executeUpdate();
            if (deletedRows == 0) {
                throw new DataAccessException("Product not deleted because it was not found: " + code);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete product", e);
        }
    }
}
