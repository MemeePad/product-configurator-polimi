package it.polimi.tiw.configurator.model;

import java.io.Serializable;
import java.math.BigDecimal;

public class Product implements Serializable {
    private static final long serialVersionUID = 1L;
    private String code;
    private String name;
    private ProductType type;
    private String description;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    public Product() {
    }

    public Product(String code, String name, ProductType type, String description, BigDecimal minPrice, BigDecimal maxPrice) {
        this.code = code;
        this.name = name;
        this.type = type;
        this.description = description;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProductType getType() {
        return type;
    }

    public void setType(ProductType type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }
}
