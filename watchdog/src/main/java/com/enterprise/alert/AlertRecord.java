package com.enterprise.alert;


import com.enterprise.model.AlertChannel;

import java.time.LocalDateTime;

public class AlertRecord {
    private final LocalDateTime createdAt;
    private final String resourceName;
    private final AlertChannel channel;
    private final String message;

    public AlertRecord(LocalDateTime createdAt, String resourceName, AlertChannel channel, String message) {
        this.createdAt = createdAt;
        this.resourceName = resourceName;
        this.channel = channel;
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getResourceName() {
        return resourceName;
    }

    public AlertChannel getChannel() {
        return channel;
    }

    public String getMessage() {
        return message;
    }
}

