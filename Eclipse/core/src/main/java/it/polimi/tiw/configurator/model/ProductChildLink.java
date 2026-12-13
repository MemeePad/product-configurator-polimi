package it.polimi.tiw.configurator.model;

import java.io.Serializable;

public class ProductChildLink implements Serializable {
    private static final long serialVersionUID = 1L;
    private String parentProductCode;
    private String childProductCode;

    public ProductChildLink() {
    }

    public ProductChildLink(String parentProductCode, String childProductCode) {
        this.parentProductCode = parentProductCode;
        this.childProductCode = childProductCode;
    }

    public String getParentProductCode() {
        return parentProductCode;
    }

    public void setParentProductCode(String parentProductCode) {
        this.parentProductCode = parentProductCode;
    }

    public String getChildProductCode() {
        return childProductCode;
    }

    public void setChildProductCode(String childProductCode) {
        this.childProductCode = childProductCode;
    }
}
