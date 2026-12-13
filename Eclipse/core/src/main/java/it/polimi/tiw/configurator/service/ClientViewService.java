package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.ConfigurationDao;
import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.dao.ProductStructureDao;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.ProductChildLink;
import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Sku;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ClientViewService {
    private static final int DEFAULT_PAGE_SIZE = 10;

    public ClientDashboardData loadDashboardData(long clientUserId) {
        return loadDashboardData(clientUserId, 1, DEFAULT_PAGE_SIZE);
    }

    public ClientDashboardData loadDashboardData(long clientUserId, int page, int pageSize) {
        if (clientUserId <= 0) {
            throw new ValidationException("clientUserId must be positive");
        }
        if (pageSize <= 0) {
            throw new ValidationException("pageSize must be positive");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ConfigurationDao configurationDao = daoFactory.configurationDao();

            List<Product> allTopLevelComposites = productDao.findRootProducts().stream()
                    .filter(p -> p.getType() == ProductType.COMPOSITE)
                    .sorted(Comparator.comparing(Product::getName, Comparator.nullsLast(Comparator.naturalOrder())).reversed()
                            .thenComparing(Product::getCode, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                    .collect(Collectors.toList());

            int totalRootProducts = allTopLevelComposites.size();
            int safePage = Math.max(page, 1);
            int from = Math.min((safePage - 1) * pageSize, totalRootProducts);
            int to = Math.min(from + pageSize, totalRootProducts);
            List<Product> rootProducts = allTopLevelComposites.subList(from, to);
            boolean hasPreviousPage = safePage > 1;
            boolean hasNextPage = to < totalRootProducts;

            List<Configuration> configurations = configurationDao.findByClientUserId(clientUserId);
            List<ConfigurationView> configurationViews = new ArrayList<>();

            for (Configuration configuration : configurations) {
                List<ConfigurationItem> items = configurationDao.findItemsByConfigurationId(configuration.getId());
                BigDecimal total = items.stream()
                        .map(ConfigurationItem::getSelectedPrice)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                configurationViews.add(new ConfigurationView(configuration, items, total));
            }

            return new ClientDashboardData(
                    rootProducts,
                    configurationViews,
                    safePage,
                    pageSize,
                    totalRootProducts,
                    hasPreviousPage,
                    hasNextPage
            );
        });
    }

    public ConfigurationDraftData loadConfigurationDraft(String rootProductCode) {
        if (rootProductCode == null || rootProductCode.isBlank()) {
            throw new ValidationException("rootProductCode is required");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ProductDao productDao = daoFactory.productDao();
            ProductStructureDao productStructureDao = daoFactory.productStructureDao();
            SkuDao skuDao = daoFactory.skuDao();

            Product root = productDao.findByCode(rootProductCode)
                    .orElseThrow(() -> new ValidationException("Root product not found: " + rootProductCode));

            List<Product> simpleProducts = productDao.findSimpleProductsInTree(rootProductCode);
            Map<String, Product> productByCode = productDao.findAll().stream()
                    .collect(Collectors.toMap(Product::getCode, p -> p));
            List<SelectableSimpleProduct> selectables = new ArrayList<>();
            for (Product simpleProduct : simpleProducts) {
                List<Sku> skus = skuDao.findByProductCode(simpleProduct.getCode());
                selectables.add(new SelectableSimpleProduct(simpleProduct, skus));
            }
            ProductTreeNode rootNode = buildTreeNode(root, productByCode, productStructureDao, skuDao);

            return new ConfigurationDraftData(root, rootNode, selectables);
        });
    }

    public ConfigurationDetailData loadConfigurationDetailForClient(long configurationId, long clientUserId) {
        if (configurationId <= 0 || clientUserId <= 0) {
            throw new ValidationException("configurationId and clientUserId must be positive");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();

            Configuration configuration = configurationDao.findById(configurationId)
                    .orElseThrow(() -> new ValidationException("Configuration not found: " + configurationId));
            if (!configuration.getClientUserId().equals(clientUserId)) {
                throw new ValidationException("You can access only your own configurations");
            }

            List<ConfigurationItem> items = configurationDao.findItemsByConfigurationId(configurationId);
            BigDecimal total = items.stream()
                    .map(ConfigurationItem::getSelectedPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            List<SelectedItemDetail> selectedItems = new ArrayList<>();
            for (ConfigurationItem item : items) {
                Product simpleProduct = productDao.findByCode(item.getSimpleProductCode())
                        .orElseThrow(() -> new ValidationException("Simple product not found: " + item.getSimpleProductCode()));
                Sku selectedSku = skuDao.findByCode(item.getSelectedSkuCode())
                        .orElseThrow(() -> new ValidationException("SKU not found: " + item.getSelectedSkuCode()));
                selectedItems.add(new SelectedItemDetail(simpleProduct, selectedSku, item.getSelectedPrice()));
            }

            return new ConfigurationDetailData(configuration, selectedItems, total);
        });
    }

    private ProductTreeNode buildTreeNode(
            Product current,
            Map<String, Product> productByCode,
            ProductStructureDao productStructureDao,
            SkuDao skuDao
    ) {
        if (current.getType() == ProductType.SIMPLE) {
            return new ProductTreeNode(current, List.of(), skuDao.findByProductCode(current.getCode()));
        }

        List<ProductChildLink> childLinks = productStructureDao.findChildren(current.getCode());
        List<Product> childProducts = new ArrayList<>();
        for (ProductChildLink childLink : childLinks) {
            Product child = productByCode.get(childLink.getChildProductCode());
            if (child != null) {
                childProducts.add(child);
            }
        }
        childProducts.sort(Comparator.comparing(Product::getName, Comparator.nullsLast(Comparator.naturalOrder())));

        List<ProductTreeNode> children = new ArrayList<>();
        for (Product childProduct : childProducts) {
            children.add(buildTreeNode(childProduct, productByCode, productStructureDao, skuDao));
        }
        return new ProductTreeNode(current, children, List.of());
    }

    public record ClientDashboardData(
            List<Product> rootProducts,
            List<ConfigurationView> configurations,
            int page,
            int pageSize,
            int totalRootProducts,
            boolean hasPreviousPage,
            boolean hasNextPage
    ) {
    }

    public record ConfigurationView(
            Configuration configuration,
            List<ConfigurationItem> items,
            BigDecimal totalPrice
    ) {
    }

    public record ConfigurationDraftData(
            Product rootProduct,
            ProductTreeNode rootNode,
            List<SelectableSimpleProduct> selectableSimpleProducts
    ) {
    }

    public record ProductTreeNode(
            Product product,
            List<ProductTreeNode> children,
            List<Sku> availableSkus
    ) {
    }

    public record SelectableSimpleProduct(
            Product simpleProduct,
            List<Sku> skus
    ) {
    }

    public record ConfigurationDetailData(
            Configuration configuration,
            List<SelectedItemDetail> selectedItems,
            BigDecimal totalPrice
    ) {
    }

    public record SelectedItemDetail(
            Product simpleProduct,
            Sku selectedSku,
            BigDecimal selectedPrice
    ) {
    }
}
