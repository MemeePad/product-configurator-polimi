package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.dao.ProductStructureDao;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.ProductChildLink;
import it.polimi.tiw.configurator.model.ProductSkuLink;
import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Sku;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class ProductService {

    public void createSimpleProduct(Product product, List<String> initialSkuCodes) {
        validateProductBase(product);
        if (product.getType() != ProductType.SIMPLE) {
            throw new ValidationException("Product type must be SIMPLE");
        }
        if (initialSkuCodes == null || initialSkuCodes.isEmpty()) {
            throw new ValidationException("A SIMPLE product must have at least one SKU");
        }

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            ensureProductCodeUnique(productDao, product.getCode());
            ensureSkuCodesExistAndUnique(skuDao, initialSkuCodes);

            product.setMinPrice(BigDecimal.ZERO);
            product.setMaxPrice(BigDecimal.ZERO);
            productDao.create(product);

            for (String skuCode : initialSkuCodes) {
                structureDao.addSkuToProduct(product.getCode(), skuCode);
            }

            refreshPriceRangeUpwards(product.getCode(), daoFactory);
            return null;
        });
    }

    public void createCompositeProduct(Product product) {
        createCompositeProduct(product, List.of());
    }

    public void createCompositeProduct(Product product, List<String> initialChildProductCodes) {
        validateProductBase(product);
        if (product.getType() != ProductType.COMPOSITE) {
            throw new ValidationException("Product type must be COMPOSITE");
        }

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            ensureProductCodeUnique(productDao, product.getCode());
            product.setMinPrice(BigDecimal.ZERO);
            product.setMaxPrice(BigDecimal.ZERO);
            productDao.create(product);

            if (initialChildProductCodes != null && !initialChildProductCodes.isEmpty()) {
                Set<String> uniqueChildren = new HashSet<>();
                for (String childCode : initialChildProductCodes) {
                    requireCode(childCode, "childProductCode");
                    if (!uniqueChildren.add(childCode)) {
                        throw new ValidationException("Duplicated child product code in input: " + childCode);
                    }
                    if (Objects.equals(product.getCode(), childCode)) {
                        throw new ValidationException("Parent and child must be different");
                    }
                    Product childProduct = productDao.findByCode(childCode)
                            .orElseThrow(() -> new ValidationException("Child product not found: " + childCode));
                    if (structureDao.findParent(childProduct.getCode()).isPresent()) {
                        throw new ValidationException("Child product already used in another composite: " + childCode);
                    }
                    structureDao.addChild(product.getCode(), childCode);
                }
                refreshPriceRangeUpwards(product.getCode(), daoFactory);
            }
            return null;
        });
    }

    public void addSkuToSimpleProduct(String productCode, String skuCode) {
        requireCode(productCode, "productCode");
        requireCode(skuCode, "skuCode");
        requireIntegerCode(productCode, "productCode");
        requireIntegerCode(skuCode, "skuCode");

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            Product product = productDao.findByCode(productCode)
                    .orElseThrow(() -> new ValidationException("Product not found: " + productCode));
            if (product.getType() != ProductType.SIMPLE) {
                throw new ValidationException("SKU can be linked only to SIMPLE products");
            }

            skuDao.findByCode(skuCode)
                    .orElseThrow(() -> new ValidationException("SKU not found: " + skuCode));

            boolean alreadyLinked = structureDao.findSkuLinksByProduct(productCode).stream()
                    .map(ProductSkuLink::getSkuCode)
                    .anyMatch(skuCode::equals);
            if (alreadyLinked) {
                throw new ValidationException("SKU already linked to product");
            }

            structureDao.addSkuToProduct(productCode, skuCode);
            refreshPriceRangeUpwards(productCode, daoFactory);
            return null;
        });
    }

    public void removeSkuFromSimpleProduct(String productCode, String skuCode) {
        requireCode(productCode, "productCode");
        requireCode(skuCode, "skuCode");
        requireIntegerCode(productCode, "productCode");
        requireIntegerCode(skuCode, "skuCode");

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            Product product = productDao.findByCode(productCode)
                    .orElseThrow(() -> new ValidationException("Product not found: " + productCode));
            if (product.getType() != ProductType.SIMPLE) {
                throw new ValidationException("SKU can be unlinked only from SIMPLE products");
            }

            List<ProductSkuLink> links = structureDao.findSkuLinksByProduct(productCode);
            boolean linked = links.stream().map(ProductSkuLink::getSkuCode).anyMatch(skuCode::equals);
            if (!linked) {
                throw new ValidationException("SKU is not linked to product");
            }
            if (links.size() <= 1) {
                throw new ValidationException("A SIMPLE product must keep at least one SKU");
            }

            structureDao.removeSkuFromProduct(productCode, skuCode);
            refreshPriceRangeUpwards(productCode, daoFactory);
            return null;
        });
    }

    public void addChildToCompositeProduct(String parentProductCode, String childProductCode) {
        requireCode(parentProductCode, "parentProductCode");
        requireCode(childProductCode, "childProductCode");
        requireIntegerCode(parentProductCode, "parentProductCode");
        requireIntegerCode(childProductCode, "childProductCode");

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            Product parent = productDao.findByCode(parentProductCode)
                    .orElseThrow(() -> new ValidationException("Parent product not found: " + parentProductCode));
            productDao.findByCode(childProductCode)
                    .orElseThrow(() -> new ValidationException("Child product not found: " + childProductCode));

            if (parent.getType() != ProductType.COMPOSITE) {
                throw new ValidationException("Only COMPOSITE products can have children");
            }
            if (Objects.equals(parentProductCode, childProductCode)) {
                throw new ValidationException("Parent and child must be different");
            }
            if (structureDao.findParent(childProductCode).isPresent()) {
                throw new ValidationException("Each product can have only one parent");
            }

            structureDao.addChild(parentProductCode, childProductCode);
            refreshPriceRangeUpwards(parentProductCode, daoFactory);
            return null;
        });
    }

    public void removeChildFromCompositeProduct(String childProductCode) {
        requireCode(childProductCode, "childProductCode");
        requireIntegerCode(childProductCode, "childProductCode");

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductStructureDao structureDao = daoFactory.productStructureDao();
            Optional<String> parentCode = structureDao.findParent(childProductCode);
            if (parentCode.isEmpty()) {
                throw new ValidationException("Child is not linked to any parent");
            }

            structureDao.removeChild(childProductCode);
            refreshPriceRangeUpwards(parentCode.get(), daoFactory);
            return null;
        });
    }

    public void deleteProduct(String productCode) {
        requireCode(productCode, "productCode");
        requireIntegerCode(productCode, "productCode");

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            productDao.findByCode(productCode)
                    .orElseThrow(() -> new ValidationException("Product not found: " + productCode));

            Optional<String> parentCode = structureDao.findParent(productCode);
            productDao.deleteByCode(productCode);
            parentCode.ifPresent(code -> refreshPriceRangeUpwards(code, daoFactory));
            return null;
        });
    }

    public void refreshPriceRange(String productCode) {
        requireCode(productCode, "productCode");
        requireIntegerCode(productCode, "productCode");
        TransactionManager.inTransaction(connection -> {
            refreshPriceRangeUpwards(productCode, new JdbcDaoFactory(connection));
            return null;
        });
    }

    public void updateProductAttributes(String productCode, String name, String description) {
        requireCode(productCode, "productCode");
        requireIntegerCode(productCode, "productCode");
        if (name == null || name.isBlank()) {
            throw new ValidationException("product.name is required");
        }

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            Product existing = productDao.findByCode(productCode)
                    .orElseThrow(() -> new ValidationException("Product not found: " + productCode));

            existing.setName(name.trim());
            existing.setDescription(description == null || description.isBlank() ? null : description.trim());
            productDao.update(existing);
            refreshPriceRangeUpwards(productCode, daoFactory);
            return null;
        });
    }

    private void refreshPriceRangeUpwards(String startCode, JdbcDaoFactory daoFactory) {
        ProductDao productDao = daoFactory.productDao();
        ProductStructureDao structureDao = daoFactory.productStructureDao();
        SkuDao skuDao = daoFactory.skuDao();

        String cursor = startCode;
        while (cursor != null) {
            String currentCode = cursor;
            Product product = productDao.findByCode(cursor)
                    .orElseThrow(() -> new ValidationException("Product not found during price update: " + currentCode));

            PriceRange range = computePriceRange(product, productDao, structureDao, skuDao);
            productDao.updatePriceRange(cursor, range.minPrice(), range.maxPrice());

            cursor = structureDao.findParent(cursor).orElse(null);
        }
    }

    private PriceRange computePriceRange(
            Product product,
            ProductDao productDao,
            ProductStructureDao structureDao,
            SkuDao skuDao
    ) {
        if (product.getType() == ProductType.SIMPLE) {
            List<Sku> skus = skuDao.findByProductCode(product.getCode());
            if (skus.isEmpty()) {
                throw new ValidationException("A SIMPLE product must have at least one SKU: " + product.getCode());
            }

            BigDecimal min = skus.stream().map(Sku::getPrice).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            BigDecimal max = skus.stream().map(Sku::getPrice).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            return new PriceRange(min, max);
        }

        List<ProductChildLink> children = structureDao.findChildren(product.getCode());
        if (children.isEmpty()) {
            return new PriceRange(BigDecimal.ZERO, BigDecimal.ZERO);
        }

        BigDecimal min = BigDecimal.ZERO;
        BigDecimal max = BigDecimal.ZERO;

        for (ProductChildLink child : children) {
            Product childProduct = productDao.findByCode(child.getChildProductCode())
                    .orElseThrow(() -> new ValidationException("Child product not found: " + child.getChildProductCode()));
            PriceRange childRange = computePriceRange(childProduct, productDao, structureDao, skuDao);
            min = min.add(childRange.minPrice());
            max = max.add(childRange.maxPrice());
        }

        return new PriceRange(min, max);
    }

    private void validateProductBase(Product product) {
        if (product == null) {
            throw new ValidationException("Product is required");
        }
        requireCode(product.getCode(), "product.code");
        requireIntegerCode(product.getCode(), "product.code");
        if (product.getName() == null || product.getName().isBlank()) {
            throw new ValidationException("Product name is required");
        }
        if (product.getType() == null) {
            throw new ValidationException("Product type is required");
        }
    }

    private void ensureProductCodeUnique(ProductDao productDao, String code) {
        if (productDao.findByCode(code).isPresent()) {
            throw new ValidationException("Product code already exists: " + code);
        }
    }

    private void ensureSkuCodesExistAndUnique(SkuDao skuDao, List<String> skuCodes) {
        Set<String> distinctCodes = new HashSet<>();
        for (String skuCode : skuCodes) {
            requireCode(skuCode, "skuCode");
            requireIntegerCode(skuCode, "skuCode");
            if (!distinctCodes.add(skuCode)) {
                throw new ValidationException("Duplicated SKU code in input: " + skuCode);
            }
            skuDao.findByCode(skuCode)
                    .orElseThrow(() -> new ValidationException("SKU not found: " + skuCode));
        }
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
