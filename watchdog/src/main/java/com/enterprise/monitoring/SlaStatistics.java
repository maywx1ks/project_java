package com.enterprise.monitoring;


//Zbiera statystyki SLA: liczbe kontroli, awarie, uptime i srednie opoznienie.
public class SlaStatistics {
    private int totalChecks;
    private int successfulChecks;
    private int failedChecks;
    private long totalLatencyMs;
    private long downtimeSeconds;

    public void record(CheckResult result) {
        record(result, 0);
    }

    public void record(CheckResult result, int intervalSeconds) {
        totalChecks++;
        totalLatencyMs += Math.max(0, result.getLatencyMs());
        if (result.getStatus() == MonitoringStatus.UP) {
            successfulChecks++;
        } else if (result.getStatus() == MonitoringStatus.DOWN) {
            failedChecks++;
            downtimeSeconds += Math.max(1, intervalSeconds);
        }
    }

    public int getTotalChecks() {
        return totalChecks;
    }

    public int getFailedChecks() {
        return failedChecks;
    }

    public double getUptimePercent() {
        if (totalChecks == 0) {
            return 0.0;
        }
        return (successfulChecks * 100.0) / totalChecks;
    }

    public long getAverageLatencyMs() {
        if (totalChecks == 0) {
            return 0;
        }
        return totalLatencyMs / totalChecks;
    }

    public long getDowntimeSeconds() {
        return downtimeSeconds;
    }

    public boolean isSlaViolated(double targetPercent) {
        return totalChecks > 0 && getUptimePercent() < targetPercent;
    }
}

