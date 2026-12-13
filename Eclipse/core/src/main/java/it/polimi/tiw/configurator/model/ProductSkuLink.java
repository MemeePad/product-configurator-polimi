package it.polimi.tiw.configurator.model;

import java.io.Serializable;

public class ProductSkuLink implements Serializable {
    private static final long serialVersionUID = 1L;
    private String productCode;
    private String skuCode;

    public ProductSkuLink() {
    }

    public ProductSkuLink(String productCode, String skuCode) {
        this.productCode = productCode;
        this.skuCode = skuCode;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }
}
