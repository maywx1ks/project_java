package com.enterprise.ui;


import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.SlaStatistics;
import com.enterprise.model.Resource;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;

public class SlaReportDialog extends JDialog {
    private static final String[] COLUMNS = {
            "Name", "Type", "Current status", "SLA target", "Uptime",
            "Downtime", "Avg latency", "Checks", "Incidents", "SLA result"
    };

    public SlaReportDialog(JFrame owner, ResourceTableModel resourceTableModel) {
        super(owner, "SLA Report", true);
        buildLayout(resourceTableModel);
        setMinimumSize(new Dimension(900, 420));
        setLocationRelativeTo(owner);
    }

    private void buildLayout(ResourceTableModel resourceTableModel) {
        DefaultTableModel reportModel = new DefaultTableModel(COLUMNS, 0);
        for (int row = 0; row < resourceTableModel.getRowCount(); row++) {
            Resource resource = resourceTableModel.getResourceAt(row);
            CheckResult result = resourceTableModel.getResultAt(row);
            SlaStatistics statistics = resourceTableModel.getStatisticsAt(row);
            double target = resource.getMonitoringConfig().getSlaTargetPercent();
            reportModel.addRow(new Object[]{
                    resource.getName(),
                    resource.getType(),
                    result.getStatus(),
                    formatPercent(target),
                    formatPercent(statistics.getUptimePercent()),
                    formatDuration(statistics.getDowntimeSeconds()),
                    statistics.getAverageLatencyMs() + "ms",
                    statistics.getTotalChecks(),
                    statistics.getFailedChecks(),
                    statistics.isSlaViolated(target) ? "VIOLATED" : "OK"
            });
        }

        JTable reportTable = new JTable(reportModel);
        reportTable.setAutoCreateRowSorter(true);
        reportTable.setDefaultRenderer(Object.class, new SlaReportRenderer());
        add(new JScrollPane(reportTable), BorderLayout.CENTER);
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

