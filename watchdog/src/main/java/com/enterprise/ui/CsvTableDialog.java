package com.enterprise.ui;


import com.enterprise.storage.CsvTableData;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

public class CsvTableDialog extends JDialog {
    public CsvTableDialog(JFrame owner, String title, CsvTableData data) {
        super(owner, title, true);
        buildLayout(data);
        setMinimumSize(new Dimension(850, 420));
        setLocationRelativeTo(owner);
    }

    private void buildLayout(CsvTableData data) {
        if (data.getRows().isEmpty()) {
            add(new JLabel("No archived rows yet.", JLabel.CENTER), BorderLayout.CENTER);
            return;
        }

        DefaultTableModel model = new DefaultTableModel(toColumnArray(data.getColumns()), 0);
        for (List<String> row : data.getRows()) {
            model.addRow(toRowArray(row, data.getColumns().size()));
        }

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private String[] toColumnArray(List<String> columns) {
        return columns.toArray(new String[columns.size()]);
    }

    private Object[] toRowArray(List<String> row, int columnCount) {
        Object[] values = new Object[columnCount];
        for (int i = 0; i < columnCount; i++) {
            values[i] = i < row.size() ? row.get(i) : "";
        }
        return values;
    }
}

