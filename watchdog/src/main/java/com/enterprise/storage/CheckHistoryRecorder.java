package com.enterprise.storage;


// Pomocniczy zapis historii kontroli i incydentow do plikow CSV.
import com.enterprise.monitoring.CheckResult;
import com.enterprise.model.Resource;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class CheckHistoryRecorder {
    private static final String CHECK_HEADER = "checkedAt,resourceName,resourceType,status,latencyMs,message";
    private static final String INCIDENT_HEADER = "checkedAt,resourceName,resourceType,status,message";
    private final Path checksFile;
    private final Path incidentsFile;

    public CheckHistoryRecorder(Path dataDirectory) {
        this.checksFile = dataDirectory.resolve("check_history.csv");
        this.incidentsFile = dataDirectory.resolve("incidents.csv");
    }

    public void recordCheck(Resource resource, CheckResult result) throws IOException {
        ensureFile(checksFile, CHECK_HEADER);
        append(checksFile, CsvUtil.row(
                String.valueOf(result.getCheckedAt()),
                resource.getName(),
                resource.getType().name(),
                result.getStatus().name(),
                String.valueOf(result.getLatencyMs()),
                result.getMessage()
        ));
    }

    public void recordIncident(Resource resource, CheckResult result) throws IOException {
        ensureFile(incidentsFile, INCIDENT_HEADER);
        append(incidentsFile, CsvUtil.row(
                String.valueOf(result.getCheckedAt()),
                resource.getName(),
                resource.getType().name(),
                result.getStatus().name(),
                result.getMessage()
        ));
    }

    public CsvTableData loadChecks() throws IOException {
        return loadTable(checksFile, CHECK_HEADER);
    }

    public CsvTableData loadIncidents() throws IOException {
        return loadTable(incidentsFile, INCIDENT_HEADER);
    }

    public void clear() throws IOException {
        rewriteWithHeader(checksFile, CHECK_HEADER);
        rewriteWithHeader(incidentsFile, INCIDENT_HEADER);
    }

    private void ensureFile(Path file, String header) throws IOException {
        Files.createDirectories(file.getParent());
        if (!Files.exists(file)) {
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write(header);
                writer.newLine();
            }
        }
    }

    private void append(Path file, String row) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
            writer.write(row);
            writer.newLine();
        }
    }

    private void rewriteWithHeader(Path file, String header) throws IOException {
        Files.createDirectories(file.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(header);
            writer.newLine();
        }
    }

    private CsvTableData loadTable(Path file, String fallbackHeader) throws IOException {
        if (!Files.exists(file)) {
            return new CsvTableData(CsvUtil.parseLine(fallbackHeader), new ArrayList<List<String>>());
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            return new CsvTableData(CsvUtil.parseLine(fallbackHeader), new ArrayList<List<String>>());
        }

        List<String> columns = CsvUtil.parseLine(lines.get(0));
        List<List<String>> rows = new ArrayList<List<String>>();
        for (int i = 1; i < lines.size(); i++) {
            if (!lines.get(i).trim().isEmpty()) {
                rows.add(CsvUtil.parseLine(lines.get(i)));
            }
        }
        return new CsvTableData(columns, rows);
    }
}

