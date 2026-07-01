package com.enterprise.model;


//Glowny model monitorowanego zasobu razem z walidacja podstawowych danych.
public class Resource {
    private String name;
    private ResourceType type;
    private ConnectionConfig connectionConfig;
    private MonitoringConfig monitoringConfig;
    private AssertionConfig assertionConfig;
    private AlertConfig alertConfig;

    public Resource() {
    }

    public Resource(String name, ResourceType type, ConnectionConfig connectionConfig,
                    MonitoringConfig monitoringConfig, AssertionConfig assertionConfig,
                    AlertConfig alertConfig) {
        this.name = name;
        this.type = type;
        this.connectionConfig = connectionConfig;
        this.monitoringConfig = monitoringConfig;
        this.assertionConfig = assertionConfig;
        this.alertConfig = alertConfig;
    }

    public void validate() {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Resource name is required.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Resource type is required.");
        }
        if (connectionConfig == null) {
            throw new IllegalArgumentException("Connection config is required.");
        }
        if (monitoringConfig == null) {
            throw new IllegalArgumentException("Monitoring config is required.");
        }
        if (monitoringConfig.getIntervalSeconds() <= 0) {
            throw new IllegalArgumentException("Interval must be greater than 0.");
        }
        if (monitoringConfig.getTimeoutSeconds() <= 0) {
            throw new IllegalArgumentException("Timeout must be greater than 0.");
        }
        if (monitoringConfig.getSlaTargetPercent() < 0 || monitoringConfig.getSlaTargetPercent() > 100) {
            throw new IllegalArgumentException("SLA target must be between 0 and 100.");
        }
        if (type == ResourceType.TCP || type == ResourceType.UDP) {
            int port = connectionConfig.getPort();
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException(type + " port must be between 1 and 65535.");
            }
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ResourceType getType() {
        return type;
    }

    public void setType(ResourceType type) {
        this.type = type;
    }

    public ConnectionConfig getConnectionConfig() {
        return connectionConfig;
    }

    public void setConnectionConfig(ConnectionConfig connectionConfig) {
        this.connectionConfig = connectionConfig;
    }

    public MonitoringConfig getMonitoringConfig() {
        return monitoringConfig;
    }

    public void setMonitoringConfig(MonitoringConfig monitoringConfig) {
        this.monitoringConfig = monitoringConfig;
    }

    public AssertionConfig getAssertionConfig() {
        return assertionConfig;
    }

    public void setAssertionConfig(AssertionConfig assertionConfig) {
        this.assertionConfig = assertionConfig;
    }

    public AlertConfig getAlertConfig() {
        return alertConfig;
    }

    public void setAlertConfig(AlertConfig alertConfig) {
        this.alertConfig = alertConfig;
    }

    @Override
    public String toString() {
        return name + " (" + type + ")";
    }
}

