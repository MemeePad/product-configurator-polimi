package it.polimi.tiw.configurator.model;

import java.io.Serializable;
import java.math.BigDecimal;

public class ConfigurationItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long configurationId;
    private String simpleProductCode;
    private String selectedSkuCode;
    private BigDecimal selectedPrice;

    public ConfigurationItem() {
    }

    public ConfigurationItem(Long configurationId, String simpleProductCode, String selectedSkuCode, BigDecimal selectedPrice) {
        this.configurationId = configurationId;
        this.simpleProductCode = simpleProductCode;
        this.selectedSkuCode = selectedSkuCode;
        this.selectedPrice = selectedPrice;
    }

    public Long getConfigurationId() {
        return configurationId;
    }

    public void setConfigurationId(Long configurationId) {
        this.configurationId = configurationId;
    }

    public String getSimpleProductCode() {
        return simpleProductCode;
    }

    public void setSimpleProductCode(String simpleProductCode) {
        this.simpleProductCode = simpleProductCode;
    }

    public String getSelectedSkuCode() {
        return selectedSkuCode;
    }

    public void setSelectedSkuCode(String selectedSkuCode) {
        this.selectedSkuCode = selectedSkuCode;
    }

    public BigDecimal getSelectedPrice() {
        return selectedPrice;
    }

    public void setSelectedPrice(BigDecimal selectedPrice) {
        this.selectedPrice = selectedPrice;
    }
}
