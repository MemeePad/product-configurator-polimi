package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Sku;

import java.math.BigDecimal;
import java.util.List;

public class SkuService {

    public void createSku(Sku sku) {
        if (sku == null) {
            throw new ValidationException("SKU is required");
        }
        requireCode(sku.getCode(), "sku.code");
        requireIntegerCode(sku.getCode(), "sku.code");
        if (sku.getName() == null || sku.getName().isBlank()) {
            throw new ValidationException("sku.name is required");
        }
        if (sku.getPrice() == null || sku.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("sku.price must be >= 0");
        }

        TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            if (skuDao.findByCode(sku.getCode()).isPresent()) {
                throw new ValidationException("SKU code already exists: " + sku.getCode());
            }
            skuDao.create(sku);
            return null;
        });
    }

    public void deleteSku(String skuCode) {
        requireCode(skuCode, "skuCode");
        requireIntegerCode(skuCode, "skuCode");

        TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            if (skuDao.findByCode(skuCode).isEmpty()) {
                throw new ValidationException("SKU not found: " + skuCode);
            }
            skuDao.deleteByCode(skuCode);
            return null;
        });
    }

    public void updateSku(Sku sku) {
        if (sku == null) {
            throw new ValidationException("SKU is required");
        }
        requireCode(sku.getCode(), "sku.code");
        requireIntegerCode(sku.getCode(), "sku.code");
        if (sku.getName() == null || sku.getName().isBlank()) {
            throw new ValidationException("sku.name is required");
        }
        if (sku.getPrice() == null || sku.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("sku.price must be >= 0");
        }

        TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            if (skuDao.findByCode(sku.getCode()).isEmpty()) {
                throw new ValidationException("SKU not found: " + sku.getCode());
            }
            skuDao.update(sku);
            return null;
        });
    }

    public List<Sku> listAllSkus() {
        return TransactionManager.inTransaction(connection -> {
            SkuDao skuDao = new JdbcDaoFactory(connection).skuDao();
            return skuDao.findAll();
        });
    }

    private void requireCode(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required");
        }
    }

    private void requireIntegerCode(String value, String fieldName) {
        if (value == null || !value.matches("\\d+")) {
            throw new ValidationException(fieldName + " must be an integer code");
        }
    }
}
