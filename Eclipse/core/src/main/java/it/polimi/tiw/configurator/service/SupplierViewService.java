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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class SupplierViewService {

    public SupplierDashboardData loadDashboardData() {
        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();

            List<Product> products = productDao.findAll();
            List<Sku> skus = daoFactory.skuDao().findAll();
            List<ProductView> productViews = new ArrayList<>();

            for (Product product : products) {
                String code = product.getCode();
                List<String> childCodes = structureDao.findChildren(code).stream()
                        .map(ProductChildLink::getChildProductCode)
                        .toList();
                List<String> skuCodes = structureDao.findSkuLinksByProduct(code).stream()
                        .map(ProductSkuLink::getSkuCode)
                        .toList();
                String parentCode = structureDao.findParent(code).orElse(null);
                productViews.add(new ProductView(product, parentCode, childCodes, skuCodes));
            }

            return new SupplierDashboardData(productViews, skus);
        });
    }

    public SupplierCreateFormData loadCreateFormData() {
        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();
            SkuDao skuDao = daoFactory.skuDao();

            List<Sku> allSkus = new ArrayList<>(skuDao.findAll());
            allSkus.sort(Comparator.comparing(Sku::getCode, Comparator.nullsLast(Comparator.naturalOrder())).reversed());

            List<Product> availableChildren = productDao.findAll().stream()
                    .filter(product -> structureDao.findParent(product.getCode()).isEmpty())
                    .sorted(Comparator.comparing(Product::getName, Comparator.nullsLast(Comparator.naturalOrder())).reversed()
                            .thenComparing(Product::getCode, Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());

            return new SupplierCreateFormData(allSkus, availableChildren);
        });
    }

    public List<SearchResultItem> searchProductsAndSkus(String query) {
        String normalized = normalizeQuery(query);
        if (normalized == null) {
            return List.of();
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();

            List<SearchResultItem> items = new ArrayList<>();

            for (Product product : productDao.findAll()) {
                if (containsIgnoreCase(product.getName(), normalized) || containsIgnoreCase(product.getDescription(), normalized)) {
                    SearchResultType type = product.getType() == ProductType.SIMPLE
                            ? SearchResultType.SIMPLE_PRODUCT
                            : SearchResultType.COMPOSITE_PRODUCT;
                    items.add(new SearchResultItem(
                            type,
                            product.getCode(),
                            product.getName(),
                            product.getDescription() == null ? "" : product.getDescription()
                    ));
                }
            }

            for (Sku sku : skuDao.findAll()) {
                if (containsIgnoreCase(sku.getName(), normalized) || containsIgnoreCase(sku.getTechnicalDescription(), normalized)) {
                    items.add(new SearchResultItem(
                            SearchResultType.SKU,
                            sku.getCode(),
                            sku.getName(),
                            sku.getTechnicalDescription() == null ? "" : sku.getTechnicalDescription()
                    ));
                }
            }

            items.sort(Comparator.comparing(SearchResultItem::type).thenComparing(SearchResultItem::code));
            return items;
        });
    }

    public Optional<ObjectDetail> loadObjectDetail(String type, String code) {
        String normalizedType = normalizeQuery(type);
        String normalizedCode = normalizeQuery(code);
        if (normalizedType == null || normalizedCode == null) {
            return Optional.empty();
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao structureDao = daoFactory.productStructureDao();
            SkuDao skuDao = daoFactory.skuDao();

            if ("sku".equalsIgnoreCase(normalizedType)) {
                Optional<Sku> skuOptional = skuDao.findByCode(normalizedCode);
                if (skuOptional.isEmpty()) {
                    return Optional.empty();
                }
                Sku sku = skuOptional.get();
                List<String> simpleProductCodes = productDao.findAll().stream()
                        .filter(product -> product.getType() == ProductType.SIMPLE)
                        .filter(product -> structureDao.findSkuLinksByProduct(product.getCode()).stream()
                                .map(ProductSkuLink::getSkuCode)
                                .anyMatch(sku.getCode()::equals))
                        .map(Product::getCode)
                        .sorted()
                        .toList();
                return Optional.of(ObjectDetail.forSku(new SkuDetail(sku, simpleProductCodes)));
            }

            Optional<Product> productOptional = productDao.findByCode(normalizedCode);
            if (productOptional.isEmpty()) {
                return Optional.empty();
            }

            ProductNode rootNode = buildProductTree(productOptional.get(), productDao, structureDao, skuDao, new HashMap<>());
            return Optional.of(ObjectDetail.forProduct(new ProductDetail(rootNode)));
        });
    }

    private ProductNode buildProductTree(
            Product product,
            ProductDao productDao,
            ProductStructureDao structureDao,
            SkuDao skuDao,
            Map<String, ProductNode> cache
    ) {
        ProductNode existing = cache.get(product.getCode());
        if (existing != null) {
            return existing;
        }

        List<Sku> skus = product.getType() == ProductType.SIMPLE
                ? skuDao.findByProductCode(product.getCode())
                : List.of();
        List<ProductNode> children = new ArrayList<>();
        for (ProductChildLink childLink : structureDao.findChildren(product.getCode())) {
            Product child = productDao.findByCode(childLink.getChildProductCode())
                    .orElseThrow(() -> new ValidationException("Child product not found: " + childLink.getChildProductCode()));
            children.add(buildProductTree(child, productDao, structureDao, skuDao, cache));
        }

        ProductNode node = new ProductNode(product, skus, children);
        cache.put(product.getCode(), node);
        return node;
    }

    private String normalizeQuery(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean containsIgnoreCase(String haystack, String needle) {
        if (haystack == null || needle == null) {
            return false;
        }
        return haystack.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    public record ProductView(
            Product product,
            String parentCode,
            List<String> childCodes,
            List<String> skuCodes
    ) {
    }

    public record SupplierDashboardData(
            List<ProductView> products,
            List<Sku> skus
    ) {
    }

    public record SupplierCreateFormData(
            List<Sku> allSkusByCodeDesc,
            List<Product> availableProductsForCompositeByNameDesc
    ) {
    }

    public enum SearchResultType {
        COMPOSITE_PRODUCT,
        SIMPLE_PRODUCT,
        SKU
    }

    public record SearchResultItem(
            SearchResultType type,
            String code,
            String name,
            String description
    ) {
    }

    public record ObjectDetail(
            String kind,
            ProductDetail productDetail,
            SkuDetail skuDetail
    ) {
        public static ObjectDetail forProduct(ProductDetail detail) {
            return new ObjectDetail("product", detail, null);
        }

        public static ObjectDetail forSku(SkuDetail detail) {
            return new ObjectDetail("sku", null, detail);
        }
    }

    public record ProductDetail(ProductNode root) {
    }

    public record ProductNode(
            Product product,
            List<Sku> skus,
            List<ProductNode> children
    ) {
    }

    public record SkuDetail(
            Sku sku,
            List<String> linkedSimpleProductCodes
    ) {
    }
}
