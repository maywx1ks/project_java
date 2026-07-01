package com.enterprise.monitoring;


// Checker UDP, ktory wysyla testowy pakiet do hosta i portu.
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.time.LocalDateTime;

import com.enterprise.model.AssertionConfig;
import com.enterprise.model.Resource;

public class UdpResourceChecker implements ResourceChecker {
    @Override
    public CheckResult check(Resource resource) {
        String host = resource.getConnectionConfig().getHost();
        int port = resource.getConnectionConfig().getPort();
        if (host == null || host.trim().isEmpty()) {
            return new CheckResult(MonitoringStatus.DOWN, 0, "Host is required for UDP monitoring.", LocalDateTime.now());
        }

        long startedAt = System.nanoTime();
        try (DatagramSocket socket = new DatagramSocket()) {
            int timeoutMs = resource.getMonitoringConfig().getTimeoutSeconds() * 1000;
            socket.setSoTimeout(timeoutMs);
            byte[] payload = "watchdog".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            DatagramPacket packet = new DatagramPacket(payload, payload.length, InetAddress.getByName(host.trim()), port);
            socket.send(packet);
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            String latencyError = validateLatency(resource.getAssertionConfig(), latencyMs);
            if (latencyError != null) {
                return new CheckResult(MonitoringStatus.DOWN, latencyMs, latencyError, LocalDateTime.now());
            }
            return new CheckResult(MonitoringStatus.UP, latencyMs, "UDP packet sent to " + host + ":" + port, LocalDateTime.now());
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

