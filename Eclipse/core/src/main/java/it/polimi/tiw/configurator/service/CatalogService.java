package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.Sku;

import java.util.List;
import java.util.Optional;

public class CatalogService {

    public List<Product> listAllProducts() {
        return TransactionManager.inTransaction(connection -> {
            ProductDao productDao = new JdbcDaoFactory(connection).productDao();
            return productDao.findAll();
        });
    }

    public Optional<Product> findProductByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Product code is required");
        }
        return TransactionManager.inTransaction(connection -> {
            ProductDao productDao = new JdbcDaoFactory(connection).productDao();
            return productDao.findByCode(code);
        });
    }

    public List<Sku> listSkusForProduct(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            throw new ValidationException("Product code is required");
        }
        return TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            return skuDao.findByProductCode(productCode);
        });
    }

    public List<Sku> listAllSkus() {
        return TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            return skuDao.findAll();
        });
    }
}
