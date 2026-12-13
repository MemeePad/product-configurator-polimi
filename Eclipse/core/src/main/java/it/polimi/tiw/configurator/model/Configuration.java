package it.polimi.tiw.configurator.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Configuration implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long clientUserId;
    private String name;
    private String rootProductCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ConfigurationItem> items = new ArrayList<>();

    public Configuration() {
    }

    public Configuration(Long id, Long clientUserId, String name, String rootProductCode, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.clientUserId = clientUserId;
        this.name = name;
        this.rootProductCode = rootProductCode;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClientUserId() {
        return clientUserId;
    }

    public void setClientUserId(Long clientUserId) {
        this.clientUserId = clientUserId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRootProductCode() {
        return rootProductCode;
    }

    public void setRootProductCode(String rootProductCode) {
        this.rootProductCode = rootProductCode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ConfigurationItem> getItems() {
        return items;
    }

    public void setItems(List<ConfigurationItem> items) {
        this.items = items;
    }
}
