package com.enterprise.monitoring;


//Interfejs zwrotny informujacy UI, ze kontrola zasobu zostala zakonczona.
import com.enterprise.model.Resource;

public interface MonitoringListener {
    void onCheckFinished(Resource resource, CheckResult result);
}

