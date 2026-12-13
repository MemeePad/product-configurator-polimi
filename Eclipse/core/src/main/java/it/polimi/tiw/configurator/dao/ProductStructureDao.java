package it.polimi.tiw.configurator.dao;

import it.polimi.tiw.configurator.model.ProductChildLink;
import it.polimi.tiw.configurator.model.ProductSkuLink;

import java.util.List;
import java.util.Optional;

public interface ProductStructureDao {
    void addSkuToProduct(String productCode, String skuCode);

    void removeSkuFromProduct(String productCode, String skuCode);

    List<ProductSkuLink> findSkuLinksByProduct(String productCode);

    void addChild(String parentProductCode, String childProductCode);

    void removeChild(String childProductCode);

    List<ProductChildLink> findChildren(String parentProductCode);

    Optional<String> findParent(String childProductCode);
}
