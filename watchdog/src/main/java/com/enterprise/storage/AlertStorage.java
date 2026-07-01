package com.enterprise.storage;


// Pomocniczy zapis alertow do pliku CSV jako kompatybilne archiwum.
import com.enterprise.alert.AlertRecord;
import com.enterprise.model.AlertChannel;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AlertStorage {
    private static final String HEADER = "createdAt,resourceName,channel,message";
    private final Path file;

    public AlertStorage(Path file) {
        this.file = file;
    }

    public void append(AlertRecord alert) throws IOException {
        ensureFile();
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
            writer.write(CsvUtil.row(
                    String.valueOf(alert.getCreatedAt()),
                    alert.getResourceName(),
                    alert.getChannel().name(),
                    alert.getMessage()
            ));
            writer.newLine();
        }
    }

    public List<AlertRecord> load() throws IOException {
        List<AlertRecord> alerts = new ArrayList<AlertRecord>();
        if (!Files.exists(file)) {
            return alerts;
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) {
                continue;
            }
            List<String> values = CsvUtil.parseLine(lines.get(i));
            if (values.size() >= 4) {
                alerts.add(new AlertRecord(
                        LocalDateTime.parse(values.get(0)),
                        values.get(1),
                        AlertChannel.valueOf(values.get(2)),
                        values.get(3)
                ));
            }
        }
        return alerts;
    }

    public void clear() throws IOException {
        ensureFile();
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
        }
    }

    private void ensureFile() throws IOException {
        Files.createDirectories(file.getParent());
        if (!Files.exists(file)) {
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write(HEADER);
                writer.newLine();
            }
        }
    }
}

