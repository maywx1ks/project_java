package com.enterprise.service;


// Serwis zapisujacy historie kontroli oraz incydenty do CSV i H2.
import java.io.IOException;
import java.nio.file.Paths;

import com.enterprise.model.Resource;
import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.MonitoringStatus;
import com.enterprise.storage.CheckHistoryRecorder;
import com.enterprise.storage.CsvTableData;
import com.enterprise.storage.JdbcArchiveStorage;

public class HistoryService {
    /*
     * HistoryService zapisuje wyniki kontroli.
     * Kazda kontrola trafia do historii, a DOWN dodatkowo trafia do incydentow.
     */
    private final CheckHistoryRecorder historyRecorder;
    private final JdbcArchiveStorage jdbcArchiveStorage;

    public HistoryService(CheckHistoryRecorder historyRecorder, JdbcArchiveStorage jdbcArchiveStorage) {
        this.historyRecorder = historyRecorder;
        this.jdbcArchiveStorage = jdbcArchiveStorage;
    }

    public static HistoryService createDefault(JdbcArchiveStorage jdbcArchiveStorage) {
        return new HistoryService(new CheckHistoryRecorder(Paths.get("data")), jdbcArchiveStorage);
    }

    public void recordCheck(Resource resource, CheckResult result) throws IOException {
        // CSV historia jest prosta do pokazania i otwarcia w tabeli.
        historyRecorder.recordCheck(resource, result);

        // H2 historia jest bardziej "enterprise", bo dane sa w bazie.
        recordJdbcCheck(resource, result);

        // Incydent to tylko nieudana kontrola; dzieki temu mozna szybko pokazac problemy.
        if (result.getStatus() == MonitoringStatus.DOWN) {
            historyRecorder.recordIncident(resource, result);
            recordJdbcIncident(resource, result);
        }
    }

    public CsvTableData loadChecks() throws IOException {
        return historyRecorder.loadChecks();
    }

    public CsvTableData loadIncidents() throws IOException {
        return historyRecorder.loadIncidents();
    }

    public void clear() throws IOException {
        historyRecorder.clear();
        clearJdbcArchive();
    }

    private void recordJdbcCheck(Resource resource, CheckResult result) {
        try {
            jdbcArchiveStorage.recordCheck(resource, result);
        } catch (Exception ex) {
            // Blad zapisu do H2 nie blokuje calego programu.
            AppLogger.error("Could not store check in JDBC archive", ex);
        }
    }

    private void recordJdbcIncident(Resource resource, CheckResult result) {
        try {
            jdbcArchiveStorage.recordIncident(resource, result);
        } catch (Exception ex) {
            AppLogger.error("Could not store incident in JDBC archive", ex);
        }
    }

    private void clearJdbcArchive() {
        try {
            jdbcArchiveStorage.clear();
        } catch (Exception ex) {
            AppLogger.error("Could not clear JDBC archive", ex);
        }
    }
}

