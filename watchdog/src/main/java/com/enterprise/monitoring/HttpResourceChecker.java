package com.enterprise.monitoring;


// Checker HTTP dla stron WWW i REST API, sprawdza status, tekst i opoznienie.
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;

import com.enterprise.model.AssertionConfig;
import com.enterprise.model.Resource;

public class HttpResourceChecker implements ResourceChecker {
    @Override
    public CheckResult check(Resource resource) {
        String urlText = resource.getConnectionConfig().getUrl();
        if (urlText == null || urlText.trim().isEmpty()) {
            return new CheckResult(MonitoringStatus.DOWN, 0, "URL is required for HTTP monitoring.", LocalDateTime.now());
        }

        HttpURLConnection connection = null;
        long startedAt = System.nanoTime();
        try {
            connection = (HttpURLConnection) URI.create(urlText.trim()).toURL().openConnection();
            int timeoutMs = resource.getMonitoringConfig().getTimeoutSeconds() * 1000;
            connection.setConnectTimeout(timeoutMs);
            connection.setReadTimeout(timeoutMs);
            connection.setRequestMethod("GET");
            applyBasicAuth(resource, connection);

            int statusCode = connection.getResponseCode();
            String body = readBody(connection);
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;

            String assertionError = validateAssertions(resource.getAssertionConfig(), statusCode, body, latencyMs);
            if (assertionError != null) {
                return new CheckResult(MonitoringStatus.DOWN, latencyMs, assertionError, LocalDateTime.now());
            }
            return new CheckResult(MonitoringStatus.UP, latencyMs, "OK, HTTP " + statusCode, LocalDateTime.now());
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            return new CheckResult(MonitoringStatus.DOWN, latencyMs, ex.getMessage(), LocalDateTime.now());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void applyBasicAuth(Resource resource, HttpURLConnection connection) {
        String username = resource.getConnectionConfig().getUsername();
        if (username == null || username.trim().isEmpty()) {
            return;
        }
        String password = resource.getConnectionConfig().getPassword();
        String token = username + ":" + (password == null ? "" : password);
        String encoded = Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
        connection.setRequestProperty("Authorization", "Basic " + encoded);
    }

    private String validateAssertions(AssertionConfig assertionConfig, int statusCode, String body, long latencyMs) {
        if (assertionConfig == null) {
            return null;
        }
        if (assertionConfig.getExpectedStatusCode() > 0 && assertionConfig.getExpectedStatusCode() != statusCode) {
            return "Expected HTTP " + assertionConfig.getExpectedStatusCode() + ", got HTTP " + statusCode;
        }
        String requiredText = assertionConfig.getRequiredText();
        if (requiredText != null && !requiredText.trim().isEmpty() && !body.contains(requiredText)) {
            return "Required text was not found: " + requiredText;
        }
        if (assertionConfig.getMaxLatencyMs() > 0 && latencyMs > assertionConfig.getMaxLatencyMs()) {
            return "Latency " + latencyMs + "ms is greater than limit " + assertionConfig.getMaxLatencyMs() + "ms";
        }
        return null;
    }

    private String readBody(HttpURLConnection connection) throws IOException {
        InputStream stream;
        if (connection.getResponseCode() >= 400) {
            stream = connection.getErrorStream();
        } else {
            stream = connection.getInputStream();
        }
        if (stream == null) {
            return "";
        }

        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line).append('\n');
            }
        }
        return body.toString();
    }
}

