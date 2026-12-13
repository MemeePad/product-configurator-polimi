package it.polimi.tiw.configurator.dao.jdbc;

import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.ProductChildLink;
import it.polimi.tiw.configurator.model.ProductSkuLink;
import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

final class RowMappers {
    private RowMappers() {
    }

    static User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setFirstName(rs.getString("first_name"));
        user.setLastName(rs.getString("last_name"));
        user.setCity(rs.getString("city"));
        user.setAddress(rs.getString("address"));
        Date birthDate = rs.getDate("birth_date");
        user.setBirthDate(birthDate == null ? null : birthDate.toLocalDate());
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return user;
    }

    static Sku mapSku(ResultSet rs) throws SQLException {
        Sku sku = new Sku();
        sku.setCode(rs.getString("code"));
        sku.setName(rs.getString("name"));
        sku.setPhoto(rs.getString("photo"));
        sku.setTechnicalDescription(rs.getString("technical_description"));
        sku.setPrice(rs.getBigDecimal("price"));
        return sku;
    }

    static Product mapProduct(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setCode(rs.getString("code"));
        product.setName(rs.getString("name"));
        product.setType(ProductType.valueOf(rs.getString("type")));
        product.setDescription(rs.getString("description"));
        product.setMinPrice(rs.getBigDecimal("min_price"));
        product.setMaxPrice(rs.getBigDecimal("max_price"));
        return product;
    }

    static ProductSkuLink mapProductSkuLink(ResultSet rs) throws SQLException {
        return new ProductSkuLink(rs.getString("product_code"), rs.getString("sku_code"));
    }

    static ProductChildLink mapProductChildLink(ResultSet rs) throws SQLException {
        return new ProductChildLink(rs.getString("parent_product_code"), rs.getString("child_product_code"));
    }

    static Configuration mapConfiguration(ResultSet rs) throws SQLException {
        Configuration configuration = new Configuration();
        configuration.setId(rs.getLong("id"));
        configuration.setClientUserId(rs.getLong("client_user_id"));
        configuration.setName(rs.getString("name"));
        configuration.setRootProductCode(rs.getString("root_product_code"));
        configuration.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        configuration.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return configuration;
    }

    static ConfigurationItem mapConfigurationItem(ResultSet rs) throws SQLException {
        ConfigurationItem item = new ConfigurationItem();
        item.setConfigurationId(rs.getLong("configuration_id"));
        item.setSimpleProductCode(rs.getString("simple_product_code"));
        item.setSelectedSkuCode(rs.getString("selected_sku_code"));
        item.setSelectedPrice(rs.getBigDecimal("selected_price"));
        return item;
    }
}
