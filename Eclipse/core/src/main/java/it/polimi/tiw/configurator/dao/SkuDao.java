package it.polimi.tiw.configurator.dao;

import it.polimi.tiw.configurator.model.Sku;

import java.util.List;
import java.util.Optional;

public interface SkuDao {
    Optional<Sku> findByCode(String code);

    List<Sku> findAll();

    List<Sku> findByProductCode(String productCode);

    void create(Sku sku);

    void update(Sku sku);

    void deleteByCode(String code);
}
