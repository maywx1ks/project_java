package com.enterprise.ui;


import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

public class SlaReportRenderer extends DefaultTableCellRenderer {
    private static final Color OK = new Color(222, 246, 229);
    private static final Color VIOLATED = new Color(255, 223, 223);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        if (isSelected) {
            return component;
        }
        Object slaResult = table.getValueAt(row, 9);
        if ("VIOLATED".equals(String.valueOf(slaResult))) {
            component.setBackground(VIOLATED);
        } else {
            component.setBackground(OK);
        }
        return component;
    }
}

