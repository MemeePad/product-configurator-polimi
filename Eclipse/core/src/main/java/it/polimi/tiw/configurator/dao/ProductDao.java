package it.polimi.tiw.configurator.dao;

import it.polimi.tiw.configurator.model.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductDao {
    Optional<Product> findByCode(String code);

    List<Product> findAll();

    List<Product> findRootProducts();

    List<Product> findSimpleProductsInTree(String rootProductCode);

    void create(Product product);

    void update(Product product);

    void updatePriceRange(String code, BigDecimal minPrice, BigDecimal maxPrice);

    void deleteByCode(String code);
}
