package com.enterprise.monitoring;


//Wynik pojedynczej kontroli zasobu: status, czas odpowiedzi, komunikat i data.
import java.time.LocalDateTime;

public class CheckResult {
    private final MonitoringStatus status;
    private final long latencyMs;
    private final String message;
    private final LocalDateTime checkedAt;

    public CheckResult(MonitoringStatus status, long latencyMs, String message, LocalDateTime checkedAt) {
        this.status = status;
        this.latencyMs = latencyMs;
        this.message = message;
        this.checkedAt = checkedAt;
    }

    public static CheckResult unknown() {
        return new CheckResult(MonitoringStatus.UNKNOWN, 0, "Not checked yet", null);
    }

    public MonitoringStatus getStatus() {
        return status;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }
}

