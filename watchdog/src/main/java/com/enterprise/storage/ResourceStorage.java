package com.enterprise.storage;


//Pomocniczy import i eksport zasobow w formacie CSV.
import com.enterprise.model.AlertChannel;
import com.enterprise.model.AlertConfig;
import com.enterprise.model.AssertionConfig;
import com.enterprise.model.ConnectionConfig;
import com.enterprise.model.MonitoringConfig;
import com.enterprise.model.Resource;
import com.enterprise.model.ResourceType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ResourceStorage {
    private static final String HEADER = "name,type,url,host,port,username,password,intervalSeconds,timeoutSeconds,slaTargetPercent,expectedStatusCode,requiredText,maxLatencyMs,alertChannel,alertDestination,alertDelaySeconds,alertSuppressionSeconds";
    private final Path file;

    public ResourceStorage(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    public void save(List<Resource> resources) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (Resource resource : resources) {
                writer.write(toRow(resource));
                writer.newLine();
            }
        }
    }

    public List<Resource> load() throws IOException {
        List<Resource> resources = new ArrayList<Resource>();
        if (!Files.exists(file)) {
            return resources;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine();
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                resources.add(fromRow(CsvUtil.parseLine(line)));
            }
        }
        return resources;
    }

    private String toRow(Resource resource) {
        return CsvUtil.row(
                resource.getName(),
                resource.getType().name(),
                resource.getConnectionConfig().getUrl(),
                resource.getConnectionConfig().getHost(),
                String.valueOf(resource.getConnectionConfig().getPort()),
                resource.getConnectionConfig().getUsername(),
                resource.getConnectionConfig().getPassword(),
                String.valueOf(resource.getMonitoringConfig().getIntervalSeconds()),
                String.valueOf(resource.getMonitoringConfig().getTimeoutSeconds()),
                String.valueOf(resource.getMonitoringConfig().getSlaTargetPercent()),
                String.valueOf(resource.getAssertionConfig().getExpectedStatusCode()),
                resource.getAssertionConfig().getRequiredText(),
                String.valueOf(resource.getAssertionConfig().getMaxLatencyMs()),
                resource.getAlertConfig().getChannel().name(),
                resource.getAlertConfig().getDestination(),
                String.valueOf(resource.getAlertConfig().getDelaySeconds()),
                String.valueOf(resource.getAlertConfig().getSuppressionSeconds())
        );
    }

    private Resource fromRow(List<String> values) {
        if (values.size() < 14) {
            throw new IllegalArgumentException("Invalid resource CSV row.");
        }
        if (values.size() < 16) {
            return fromLegacyRow(values);
        }
        if (values.size() < 17) {
            return fromCredentialsRow(values);
        }
        return new Resource(
                values.get(0),
                ResourceType.valueOf(values.get(1)),
                new ConnectionConfig(values.get(2), values.get(3), parseInt(values.get(4)), values.get(5), values.get(6)),
                new MonitoringConfig(parseInt(values.get(7)), parseInt(values.get(8)), parseDouble(values.get(9))),
                new AssertionConfig(parseInt(values.get(10)), values.get(11), parseInt(values.get(12))),
                new AlertConfig(AlertChannel.valueOf(values.get(13)), values.get(14), parseInt(values.get(15)), parseInt(values.get(16)))
        );
    }

    private Resource fromCredentialsRow(List<String> values) {
        return new Resource(
                values.get(0),
                ResourceType.valueOf(values.get(1)),
                new ConnectionConfig(values.get(2), values.get(3), parseInt(values.get(4)), values.get(5), values.get(6)),
                new MonitoringConfig(parseInt(values.get(7)), parseInt(values.get(8)), parseDouble(values.get(9))),
                new AssertionConfig(parseInt(values.get(10)), values.get(11), parseInt(values.get(12))),
                new AlertConfig(AlertChannel.valueOf(values.get(13)), "", parseInt(values.get(14)), parseInt(values.get(15)))
        );
    }

    private Resource fromLegacyRow(List<String> values) {
        return new Resource(
                values.get(0),
                ResourceType.valueOf(values.get(1)),
                new ConnectionConfig(values.get(2), values.get(3), parseInt(values.get(4)), "", ""),
                new MonitoringConfig(parseInt(values.get(5)), parseInt(values.get(6)), parseDouble(values.get(7))),
                new AssertionConfig(parseInt(values.get(8)), values.get(9), parseInt(values.get(10))),
                new AlertConfig(AlertChannel.valueOf(values.get(11)), "", parseInt(values.get(12)), parseInt(values.get(13)))
        );
    }

    private int parseInt(String value) {
        return Integer.parseInt(value.trim());
    }

    private double parseDouble(String value) {
        return Double.parseDouble(value.trim());
    }
}

