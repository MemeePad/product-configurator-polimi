package it.polimi.tiw.configurator.dao;

import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;

import java.util.List;
import java.util.Optional;

public interface ConfigurationDao {
    long create(Configuration configuration);

    void addItem(ConfigurationItem item);

    List<Configuration> findByClientUserId(long clientUserId);

    Optional<Configuration> findById(long configurationId);

    List<ConfigurationItem> findItemsByConfigurationId(long configurationId);

    void deleteItemsByConfigurationId(long configurationId);

    void updateName(long configurationId, String name);

    void touchUpdatedAt(long configurationId);

    void deleteById(long configurationId);
}
