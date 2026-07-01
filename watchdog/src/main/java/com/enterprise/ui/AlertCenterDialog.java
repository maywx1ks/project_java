package com.enterprise.ui;


// Okno tabelaryczne pokazujace zapisane alerty.
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import com.enterprise.alert.AlertRecord;

public class AlertCenterDialog extends JDialog {
    private static final String[] COLUMNS = {"Created at", "Resource", "Channel", "Message"};
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public AlertCenterDialog(JFrame owner, List<AlertRecord> alerts) {
        super(owner, "Alert Center", true);
        buildLayout(alerts);
        setMinimumSize(new Dimension(850, 420));
        setLocationRelativeTo(owner);
    }

    private void buildLayout(List<AlertRecord> alerts) {
        if (alerts.isEmpty()) {
            add(new JLabel("No alerts yet.", JLabel.CENTER), BorderLayout.CENTER);
            return;
        }

        DefaultTableModel model = new DefaultTableModel(COLUMNS, 0);
        for (AlertRecord alert : alerts) {
            model.addRow(new Object[]{
                    FORMATTER.format(alert.getCreatedAt()),
                    alert.getResourceName(),
                    alert.getChannel(),
                    alert.getMessage()
            });
        }

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }
}

