package com.enterprise.monitoring;


// Checker sprawdzajacy, czy w systemie dziala proces o podanej nazwie.
import java.time.LocalDateTime;
import java.util.Locale;

import com.enterprise.model.Resource;

public class SystemProcessChecker implements ResourceChecker {
    @Override
    public CheckResult check(Resource resource) {
        String processName = resource.getConnectionConfig().getHost();
        if (processName == null || processName.trim().isEmpty()) {
            return new CheckResult(MonitoringStatus.DOWN, 0, "Host field must contain process name for SYSTEM_PROCESS.", LocalDateTime.now());
        }

        long startedAt = System.nanoTime();
        String expected = processName.trim().toLowerCase(Locale.ROOT);
        boolean found = ProcessHandle.allProcesses()
                .map(process -> process.info().command().orElse(""))
                .map(command -> command.toLowerCase(Locale.ROOT))
                .anyMatch(command -> command.contains(expected));
        long latencyMs = (System.nanoTime() - startedAt) / 1_000_000L;

        if (found) {
            return new CheckResult(MonitoringStatus.UP, latencyMs, "Process is running: " + processName, LocalDateTime.now());
        }
        return new CheckResult(MonitoringStatus.DOWN, latencyMs, "Process was not found: " + processName, LocalDateTime.now());
    }
}

