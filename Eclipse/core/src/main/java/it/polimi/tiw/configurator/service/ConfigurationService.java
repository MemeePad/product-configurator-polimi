package it.polimi.tiw.configurator.service;

import it.polimi.tiw.configurator.dao.ConfigurationDao;
import it.polimi.tiw.configurator.dao.ProductDao;
import it.polimi.tiw.configurator.dao.SkuDao;
import it.polimi.tiw.configurator.dao.UserDao;
import it.polimi.tiw.configurator.dao.jdbc.JdbcDaoFactory;
import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.model.User;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class ConfigurationService {

    public long createConfiguration(
            long clientUserId,
            String configurationName,
            String rootProductCode,
            Map<String, String> skuSelectionBySimpleProduct
    ) {
        if (clientUserId <= 0) {
            throw new ValidationException("clientUserId must be positive");
        }
        if (configurationName == null || configurationName.isBlank()) {
            throw new ValidationException("configurationName is required");
        }
        if (rootProductCode == null || rootProductCode.isBlank()) {
            throw new ValidationException("rootProductCode is required");
        }

        Map<String, String> selection = skuSelectionBySimpleProduct == null ? Map.of() : skuSelectionBySimpleProduct;

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            UserDao userDao = daoFactory.userDao();
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();
            ConfigurationDao configurationDao = daoFactory.configurationDao();

            User client = userDao.findById(clientUserId)
                    .orElseThrow(() -> new ValidationException("User not found: " + clientUserId));
            if (client.getRole() != Role.CLIENT) {
                throw new ValidationException("Only CLIENT users can create configurations");
            }

            productDao.findByCode(rootProductCode)
                    .orElseThrow(() -> new ValidationException("Root product not found: " + rootProductCode));

            List<Product> simpleProducts = productDao.findSimpleProductsInTree(rootProductCode);
            Set<String> requiredSimpleCodes = simpleProducts.stream()
                    .map(Product::getCode)
                    .collect(Collectors.toSet());

            validateSelectionCompleteness(requiredSimpleCodes, selection);

            Configuration configuration = new Configuration();
            configuration.setClientUserId(clientUserId);
            configuration.setName(configurationName.trim());
            configuration.setRootProductCode(rootProductCode);

            long configurationId = configurationDao.create(configuration);

            for (Product simpleProduct : simpleProducts) {
                String simpleCode = simpleProduct.getCode();
                String selectedSkuCode = selection.get(simpleCode);

                List<Sku> allowedSkus = skuDao.findByProductCode(simpleCode);
                Sku selectedSku = skuDao.findByCode(selectedSkuCode)
                        .orElseThrow(() -> new ValidationException("Selected SKU not found: " + selectedSkuCode));

                boolean allowed = allowedSkus.stream()
                        .map(Sku::getCode)
                        .anyMatch(selectedSkuCode::equals);
                if (!allowed) {
                    throw new ValidationException("SKU " + selectedSkuCode + " is not valid for product " + simpleCode);
                }

                ConfigurationItem item = new ConfigurationItem();
                item.setConfigurationId(configurationId);
                item.setSimpleProductCode(simpleCode);
                item.setSelectedSkuCode(selectedSkuCode);
                item.setSelectedPrice(selectedSku.getPrice());
                configurationDao.addItem(item);
            }

            return configurationId;
        });
    }

    public void updateConfiguration(
            long configurationId,
            long clientUserId,
            String configurationName,
            String rootProductCode,
            Map<String, String> skuSelectionBySimpleProduct
    ) {
        if (configurationId <= 0 || clientUserId <= 0) {
            throw new ValidationException("configurationId and clientUserId must be positive");
        }
        if (configurationName == null || configurationName.isBlank()) {
            throw new ValidationException("configurationName is required");
        }
        if (rootProductCode == null || rootProductCode.isBlank()) {
            throw new ValidationException("rootProductCode is required");
        }

        Map<String, String> selection = skuSelectionBySimpleProduct == null ? Map.of() : skuSelectionBySimpleProduct;

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();

            Configuration existing = configurationDao.findById(configurationId)
                    .orElseThrow(() -> new ValidationException("Configuration not found: " + configurationId));
            if (!Objects.equals(existing.getClientUserId(), clientUserId)) {
                throw new ValidationException("You can update only your own configurations");
            }
            if (!Objects.equals(existing.getRootProductCode(), rootProductCode)) {
                throw new ValidationException("rootProductCode cannot be changed");
            }

            List<Product> simpleProducts = productDao.findSimpleProductsInTree(rootProductCode);
            Set<String> requiredSimpleCodes = simpleProducts.stream()
                    .map(Product::getCode)
                    .collect(Collectors.toSet());
            validateSelectionCompleteness(requiredSimpleCodes, selection);

            configurationDao.deleteItemsByConfigurationId(configurationId);

            for (Product simpleProduct : simpleProducts) {
                String simpleCode = simpleProduct.getCode();
                String selectedSkuCode = selection.get(simpleCode);

                List<Sku> allowedSkus = skuDao.findByProductCode(simpleCode);
                Sku selectedSku = skuDao.findByCode(selectedSkuCode)
                        .orElseThrow(() -> new ValidationException("Selected SKU not found: " + selectedSkuCode));
                boolean allowed = allowedSkus.stream().map(Sku::getCode).anyMatch(selectedSkuCode::equals);
                if (!allowed) {
                    throw new ValidationException("SKU " + selectedSkuCode + " is not valid for product " + simpleCode);
                }

                ConfigurationItem item = new ConfigurationItem();
                item.setConfigurationId(configurationId);
                item.setSimpleProductCode(simpleCode);
                item.setSelectedSkuCode(selectedSkuCode);
                item.setSelectedPrice(selectedSku.getPrice());
                configurationDao.addItem(item);
            }

            configurationDao.updateName(configurationId, configurationName.trim());
            configurationDao.touchUpdatedAt(configurationId);
            return null;
        });
    }

    public long cloneConfiguration(long sourceConfigurationId, long clientUserId, String clonedConfigurationName) {
        if (sourceConfigurationId <= 0 || clientUserId <= 0) {
            throw new ValidationException("sourceConfigurationId and clientUserId must be positive");
        }
        if (clonedConfigurationName == null || clonedConfigurationName.isBlank()) {
            throw new ValidationException("clonedConfigurationName is required");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();
            ProductDao productDao = daoFactory.productDao();
            SkuDao skuDao = daoFactory.skuDao();
            UserDao userDao = daoFactory.userDao();

            Configuration source = configurationDao.findById(sourceConfigurationId)
                    .orElseThrow(() -> new ValidationException("Configuration not found: " + sourceConfigurationId));
            if (!Objects.equals(source.getClientUserId(), clientUserId)) {
                throw new ValidationException("You can clone only your own configurations");
            }

            User client = userDao.findById(clientUserId)
                    .orElseThrow(() -> new ValidationException("User not found: " + clientUserId));
            if (client.getRole() != Role.CLIENT) {
                throw new ValidationException("Only CLIENT users can create configurations");
            }
            productDao.findByCode(source.getRootProductCode())
                    .orElseThrow(() -> new ValidationException("Root product not found: " + source.getRootProductCode()));

            List<ConfigurationItem> sourceItems = configurationDao.findItemsByConfigurationId(sourceConfigurationId);
            Map<String, String> selection = sourceItems.stream()
                    .collect(Collectors.toMap(ConfigurationItem::getSimpleProductCode, ConfigurationItem::getSelectedSkuCode));

            List<Product> simpleProducts = productDao.findSimpleProductsInTree(source.getRootProductCode());
            Set<String> requiredSimpleCodes = simpleProducts.stream()
                    .map(Product::getCode)
                    .collect(Collectors.toSet());
            validateSelectionCompleteness(requiredSimpleCodes, selection);

            Configuration newConfiguration = new Configuration();
            newConfiguration.setClientUserId(clientUserId);
            newConfiguration.setName(clonedConfigurationName.trim());
            newConfiguration.setRootProductCode(source.getRootProductCode());
            long clonedId = configurationDao.create(newConfiguration);

            for (Product simpleProduct : simpleProducts) {
                String simpleCode = simpleProduct.getCode();
                String selectedSkuCode = selection.get(simpleCode);
                List<Sku> allowedSkus = skuDao.findByProductCode(simpleCode);
                Sku selectedSku = skuDao.findByCode(selectedSkuCode)
                        .orElseThrow(() -> new ValidationException("Selected SKU not found: " + selectedSkuCode));
                boolean allowed = allowedSkus.stream().map(Sku::getCode).anyMatch(selectedSkuCode::equals);
                if (!allowed) {
                    throw new ValidationException("SKU " + selectedSkuCode + " is not valid for product " + simpleCode);
                }

                ConfigurationItem item = new ConfigurationItem();
                item.setConfigurationId(clonedId);
                item.setSimpleProductCode(simpleCode);
                item.setSelectedSkuCode(selectedSkuCode);
                item.setSelectedPrice(selectedSku.getPrice());
                configurationDao.addItem(item);
            }

            return clonedId;
        });
    }

    public List<Configuration> listClientConfigurations(long clientUserId) {
        if (clientUserId <= 0) {
            throw new ValidationException("clientUserId must be positive");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();

            List<Configuration> configurations = new ArrayList<>(configurationDao.findByClientUserId(clientUserId));
            for (Configuration configuration : configurations) {
                configuration.setItems(configurationDao.findItemsByConfigurationId(configuration.getId()));
            }
            return configurations;
        });
    }

    public Configuration getClientConfigurationDetails(long configurationId, long clientUserId) {
        if (configurationId <= 0 || clientUserId <= 0) {
            throw new ValidationException("configurationId and clientUserId must be positive");
        }

        return TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();
            Configuration configuration = configurationDao.findById(configurationId)
                    .orElseThrow(() -> new ValidationException("Configuration not found: " + configurationId));
            if (!Objects.equals(configuration.getClientUserId(), clientUserId)) {
                throw new ValidationException("You can access only your own configurations");
            }
            configuration.setItems(configurationDao.findItemsByConfigurationId(configurationId));
            return configuration;
        });
    }

    public void deleteConfiguration(long configurationId, long requesterUserId) {
        if (configurationId <= 0 || requesterUserId <= 0) {
            throw new ValidationException("configurationId and requesterUserId must be positive");
        }

        TransactionManager.inTransaction(connection -> {
            JdbcDaoFactory daoFactory = new JdbcDaoFactory(connection);
            ConfigurationDao configurationDao = daoFactory.configurationDao();

            Configuration configuration = configurationDao.findById(configurationId)
                    .orElseThrow(() -> new ValidationException("Configuration not found: " + configurationId));

            if (!Objects.equals(configuration.getClientUserId(), requesterUserId)) {
                throw new ValidationException("You can delete only your own configurations");
            }

            configurationDao.deleteById(configurationId);
            return null;
        });
    }

    private void validateSelectionCompleteness(Set<String> requiredSimpleCodes, Map<String, String> selection) {
        Set<String> selectedCodes = new HashSet<>(selection.keySet());

        Set<String> missing = new HashSet<>(requiredSimpleCodes);
        missing.removeAll(selectedCodes);

        Set<String> extra = new HashSet<>(selectedCodes);
        extra.removeAll(requiredSimpleCodes);

        if (!missing.isEmpty() || !extra.isEmpty()) {
            throw new ValidationException(
                    "Invalid configuration selection. Missing products: " + missing + ", unexpected products: " + extra
            );
        }

        for (String simpleCode : requiredSimpleCodes) {
            String skuCode = selection.get(simpleCode);
            if (skuCode == null || skuCode.isBlank()) {
                throw new ValidationException("Selected SKU is required for product " + simpleCode);
            }
        }
    }
}
