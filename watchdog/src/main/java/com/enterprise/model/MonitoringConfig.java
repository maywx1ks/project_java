package com.enterprise.model;


//Konfiguracja harmonogramu monitoringu: interwal, timeout i cel SLA.
public class MonitoringConfig {
    private int intervalSeconds;
    private int timeoutSeconds;
    private double slaTargetPercent;

    public MonitoringConfig() {
    }

    public MonitoringConfig(int intervalSeconds, int timeoutSeconds) {
        this(intervalSeconds, timeoutSeconds, 99.0);
    }

    public MonitoringConfig(int intervalSeconds, int timeoutSeconds, double slaTargetPercent) {
        this.intervalSeconds = intervalSeconds;
        this.timeoutSeconds = timeoutSeconds;
        this.slaTargetPercent = slaTargetPercent;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }

    public void setIntervalSeconds(int intervalSeconds) {
        this.intervalSeconds = intervalSeconds;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public double getSlaTargetPercent() {
        return slaTargetPercent;
    }

    public void setSlaTargetPercent(double slaTargetPercent) {
        this.slaTargetPercent = slaTargetPercent;
    }

    @Override
    public String toString() {
        return "interval=" + intervalSeconds + "s, timeout=" + timeoutSeconds + "s, SLA=" + slaTargetPercent + "%";
    }
}

