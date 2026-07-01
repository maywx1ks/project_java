package com.enterprise.monitoring;


// Checker TCP, ktory probuje otworzyc socket do hosta i portu.
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalDateTime;

import com.enterprise.model.AssertionConfig;
import com.enterprise.model.Resource;

public class TcpResourceChecker implements ResourceChecker {
    @Override
    public CheckResult check(Resource resource) {
        String host = resource.getConnectionConfig().getHost();
        int port = resource.getConnectionConfig().getPort();
        if (host == null || host.trim().isEmpty()) {
            return new CheckResult(MonitoringStatus.DOWN, 0, "Host is required for TCP monitoring.", LocalDateTime.now());
        }

        long startedAt = System.nanoTime();
        try (Socket socket = new Socket()) {
            int timeoutMs = resource.getMonitoringConfig().getTimeoutSeconds() * 1000;
            socket.connect(new InetSocketAddress(host.trim(), port), timeoutMs);
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            String latencyError = validateLatency(resource.getAssertionConfig(), latencyMs);
            if (latencyError != null) {
                return new CheckResult(MonitoringStatus.DOWN, latencyMs, latencyError, LocalDateTime.now());
            }
            return new CheckResult(MonitoringStatus.UP, latencyMs, "TCP connection opened to " + host + ":" + port, LocalDateTime.now());
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            return new CheckResult(MonitoringStatus.DOWN, latencyMs, ex.getMessage(), LocalDateTime.now());
        }
    }

    private String validateLatency(AssertionConfig assertionConfig, long latencyMs) {
        if (assertionConfig != null && assertionConfig.getMaxLatencyMs() > 0 && latencyMs > assertionConfig.getMaxLatencyMs()) {
            return "Latency " + latencyMs + "ms is greater than limit " + assertionConfig.getMaxLatencyMs() + "ms";
        }
        return null;
    }
}

