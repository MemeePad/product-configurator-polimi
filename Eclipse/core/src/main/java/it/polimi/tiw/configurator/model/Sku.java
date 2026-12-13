package it.polimi.tiw.configurator.model;

import java.io.Serializable;
import java.math.BigDecimal;

public class Sku implements Serializable {
    private static final long serialVersionUID = 1L;
    private String code;
    private String name;
    private String photo;
    private String technicalDescription;
    private BigDecimal price;

    public Sku() {
    }

    public Sku(String code, String name, String photo, String technicalDescription, BigDecimal price) {
        this.code = code;
        this.name = name;
        this.photo = photo;
        this.technicalDescription = technicalDescription;
        this.price = price;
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

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getTechnicalDescription() {
        return technicalDescription;
    }

    public void setTechnicalDescription(String technicalDescription) {
        this.technicalDescription = technicalDescription;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
