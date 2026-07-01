package com.enterprise.ui;


import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;

public final class UiTheme {
    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color PANEL = Color.WHITE;
    public static final Color TEXT = new Color(32, 39, 48);
    public static final Color MUTED = new Color(92, 104, 116);
    public static final Color BORDER = new Color(217, 224, 232);
    public static final Color PRIMARY = new Color(36, 99, 179);
    public static final Color DANGER = new Color(187, 45, 59);
    public static final Color SUCCESS = new Color(34, 139, 86);
    public static final Color WARNING = new Color(181, 126, 28);

    private UiTheme() {
    }

    public static void install() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.selectionBackground", new Color(208, 225, 247));
        UIManager.put("Table.selectionForeground", TEXT);
    }

    public static void stylePrimaryButton(JButton button) {
        styleButton(button, new Color(232, 241, 255), PRIMARY, PRIMARY);
    }

    public static void styleDangerButton(JButton button) {
        styleButton(button, new Color(255, 235, 238), DANGER, DANGER);
    }

    public static void styleNeutralButton(JButton button) {
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        button.setBackground(PANEL);
        button.setForeground(TEXT);
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setForeground(TEXT);
        table.setBackground(PANEL);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(new Color(236, 241, 247));
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD));
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        return label;
    }

    public static Border panelBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static void panel(JPanel panel) {
        panel.setBackground(PANEL);
        panel.setBorder(panelBorder());
    }

    public static void emptyBorder(JComponent component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    private static void styleButton(JButton button, Color background, Color foreground, Color border) {
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        button.setBackground(background);
        button.setForeground(foreground);
    }
}

