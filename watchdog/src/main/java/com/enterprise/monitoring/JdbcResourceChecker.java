package com.enterprise.monitoring;


//Checker baz danych JDBC; otwiera polaczenie i opcjonalnie wykonuje zapytanie SQL.
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;

import com.enterprise.model.AssertionConfig;
import com.enterprise.model.Resource;

public class JdbcResourceChecker implements ResourceChecker {
    @Override
    public CheckResult check(Resource resource) {
        String jdbcUrl = resource.getConnectionConfig().getUrl();
        if (jdbcUrl == null || jdbcUrl.trim().isEmpty()) {
            return new CheckResult(MonitoringStatus.DOWN, 0, "JDBC URL is required for DATABASE monitoring.", LocalDateTime.now());
        }

        long startedAt = System.nanoTime();
        try (Connection connection = openConnection(resource, jdbcUrl.trim())) {
            executeOptionalQuery(connection, resource.getAssertionConfig());
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            String latencyError = validateLatency(resource.getAssertionConfig(), latencyMs);
            if (latencyError != null) {
                return new CheckResult(MonitoringStatus.DOWN, latencyMs, latencyError, LocalDateTime.now());
            }
            return new CheckResult(MonitoringStatus.UP, latencyMs, successMessage(resource.getAssertionConfig()), LocalDateTime.now());
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;
            return new CheckResult(MonitoringStatus.DOWN, latencyMs, ex.getMessage(), LocalDateTime.now());
        }
    }

    private Connection openConnection(Resource resource, String jdbcUrl) throws java.sql.SQLException {
        String username = resource.getConnectionConfig().getUsername();
        if (username == null || username.trim().isEmpty()) {
            return DriverManager.getConnection(jdbcUrl);
        }
        String password = resource.getConnectionConfig().getPassword();
        return DriverManager.getConnection(jdbcUrl, username, password == null ? "" : password);
    }

    private void executeOptionalQuery(Connection connection, AssertionConfig assertionConfig) throws java.sql.SQLException {
        String query = getDatabaseQuery(assertionConfig);
        if (query.isEmpty()) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute(query);
        }
    }

    private String successMessage(AssertionConfig assertionConfig) {
        if (getDatabaseQuery(assertionConfig).isEmpty()) {
            return "JDBC connection opened.";
        }
        return "JDBC connection opened and SQL query executed.";
    }

    private String getDatabaseQuery(AssertionConfig assertionConfig) {
        if (assertionConfig == null || assertionConfig.getRequiredText() == null) {
            return "";
        }
        return assertionConfig.getRequiredText().trim();
    }

    private String validateLatency(AssertionConfig assertionConfig, long latencyMs) {
        if (assertionConfig != null && assertionConfig.getMaxLatencyMs() > 0 && latencyMs > assertionConfig.getMaxLatencyMs()) {
            return "Latency " + latencyMs + "ms is greater than limit " + assertionConfig.getMaxLatencyMs() + "ms";
        }
        return null;
    }
}

