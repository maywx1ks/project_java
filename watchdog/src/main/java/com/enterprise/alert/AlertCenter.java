package com.enterprise.alert;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AlertCenter {
    private final List<AlertRecord> alerts = new ArrayList<AlertRecord>();

    public synchronized void add(AlertRecord alert) {
        alerts.add(alert);
    }

    public synchronized List<AlertRecord> findAll() {
        return Collections.unmodifiableList(new ArrayList<AlertRecord>(alerts));
    }

    public synchronized void replaceAll(List<AlertRecord> newAlerts) {
        alerts.clear();
        if (newAlerts != null) {
            alerts.addAll(newAlerts);
        }
    }

    public synchronized int size() {
        return alerts.size();
    }

    public synchronized void clear() {
        alerts.clear();
    }
}

