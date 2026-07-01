package com.enterprise.ui;


import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.SlaStatistics;
import com.enterprise.model.Resource;
import com.enterprise.repository.ResourceRepository;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class ResourceTableModel extends AbstractTableModel {
    /*
     * ResourceTableModel jest adapterem pomiedzy ResourceRepository i JTable.
     * JTable pyta model: ile jest wierszy, ile kolumn i jaka wartosc pokazac w komorce.
     */
    private static final String[] COLUMNS = {
            "Name", "Type", "Connection", "Interval", "Status", "Latency", "Last check",
            "SLA target", "Uptime", "Downtime", "Avg latency", "Checks", "Incidents", "Message"
    };
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ResourceRepository repository;

    // Aktualny wynik kontroli dla zasobu; IdentityHashMap uzywa konkretnego obiektu Resource jako klucza.
    private final Map<Resource, CheckResult> results = new IdentityHashMap<Resource, CheckResult>();

    // Statystyki SLA sa liczone podczas dzialania programu na podstawie wynikow kontroli.
    private final Map<Resource, SlaStatistics> statisticsByResource = new IdentityHashMap<Resource, SlaStatistics>();

    // Historia w pamieci sluzy do dashboardu i wykresu/listy ostatnich wynikow.
    private final Map<Resource, List<CheckResult>> historyByResource = new IdentityHashMap<Resource, List<CheckResult>>();

    public ResourceTableModel(ResourceRepository repository) {
        this.repository = repository;
    }

    @Override
    public int getRowCount() {
        return repository.findAll().size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        // JTable wywoluje te metode dla kazdej widocznej komorki tabeli.
        Resource resource = getResourceAt(rowIndex);
        switch (columnIndex) {
            case 0:
                return resource.getName();
            case 1:
                return resource.getType();
            case 2:
                return resource.getConnectionConfig();
            case 3:
                return resource.getMonitoringConfig().getIntervalSeconds() + "s";
            case 4:
                return getResult(resource).getStatus();
            case 5:
                long latency = getResult(resource).getLatencyMs();
                return latency > 0 ? latency + "ms" : "";
            case 6:
                CheckResult result = getResult(resource);
                return result.getCheckedAt() == null ? "" : TIME_FORMATTER.format(result.getCheckedAt());
            case 7:
                return formatPercent(resource.getMonitoringConfig().getSlaTargetPercent());
            case 8:
                return formatPercent(getStatistics(resource).getUptimePercent());
            case 9:
                return formatDuration(getStatistics(resource).getDowntimeSeconds());
            case 10:
                long averageLatency = getStatistics(resource).getAverageLatencyMs();
                return averageLatency > 0 ? averageLatency + "ms" : "";
            case 11:
                return getStatistics(resource).getTotalChecks();
            case 12:
                return getStatistics(resource).getFailedChecks();
            case 13:
                return getResult(resource).getMessage();
            default:
                return "";
        }
    }

    public Resource getResourceAt(int rowIndex) {
        List<Resource> resources = repository.findAll();
        return resources.get(rowIndex);
    }

    public CheckResult getResultAt(int rowIndex) {
        return getResult(getResourceAt(rowIndex));
    }

    public void updateResult(Resource resource, CheckResult result) {
        // Nowy wynik trafia do mapy wynikow, statystyk SLA i historii dashboardu.
        results.put(resource, result);
        getStatistics(resource).record(result, resource.getMonitoringConfig().getIntervalSeconds());
        getHistory(resource).add(result);
        int row = repository.findAll().indexOf(resource);
        if (row >= 0) {
            // Informujemy JTable, ze konkretny wiersz ma sie odswiezyc.
            fireTableRowsUpdated(row, row);
        }
    }

    public void restoreResult(Resource resource, CheckResult result) {
        results.put(resource, result);
        getStatistics(resource).record(result, resource.getMonitoringConfig().getIntervalSeconds());
        getHistory(resource).add(result);
    }

    public SlaStatistics getStatisticsAt(int rowIndex) {
        return getStatistics(getResourceAt(rowIndex));
    }

    public List<CheckResult> getHistoryAt(int rowIndex) {
        return Collections.unmodifiableList(getHistory(getResourceAt(rowIndex)));
    }

    public void refresh() {
        // Pelne odswiezenie po dodaniu/usunieciu/importowaniu zasobow.
        fireTableDataChanged();
    }

    public void clearRuntimeData() {
        results.clear();
        statisticsByResource.clear();
        historyByResource.clear();
        fireTableDataChanged();
    }

    private CheckResult getResult(Resource resource) {
        // Nowy zasob nie ma jeszcze wyniku, wiec pokazujemy UNKNOWN.
        CheckResult result = results.get(resource);
        return result == null ? CheckResult.unknown() : result;
    }

    private SlaStatistics getStatistics(Resource resource) {
        SlaStatistics statistics = statisticsByResource.get(resource);
        if (statistics == null) {
            statistics = new SlaStatistics();
            statisticsByResource.put(resource, statistics);
        }
        return statistics;
    }

    private List<CheckResult> getHistory(Resource resource) {
        List<CheckResult> history = historyByResource.get(resource);
        if (history == null) {
            history = new ArrayList<CheckResult>();
            historyByResource.put(resource, history);
        }
        return history;
    }

    private String formatPercent(double value) {
        return String.format("%.2f%%", value);
    }

    private String formatDuration(long seconds) {
        long minutes = seconds / 60;
        long remainingSeconds = seconds % 60;
        if (minutes == 0) {
            return remainingSeconds + "s";
        }
        return minutes + "m " + remainingSeconds + "s";
    }
}

