package com.enterprise.ui;


import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

public class SummaryPanel extends JPanel {
    private final JLabel totalLabel = new JLabel("Total: 0");
    private final JLabel upLabel = new JLabel("UP: 0");
    private final JLabel downLabel = new JLabel("DOWN: 0");
    private final JLabel warningLabel = new JLabel("WARNING: 0");
    private final JLabel slaLabel = new JLabel("SLA violations: 0");
    private final JLabel monitoringLabel = new JLabel("Monitoring: stopped");

    public SummaryPanel() {
        super(new FlowLayout(FlowLayout.LEFT, 8, 0));
        setBackground(UiTheme.BACKGROUND);
        add(card(totalLabel, new Color(230, 236, 244)));
        add(card(upLabel, new Color(218, 244, 228)));
        add(card(downLabel, new Color(255, 224, 224)));
        add(card(warningLabel, new Color(255, 242, 204)));
        add(card(slaLabel, new Color(237, 228, 255)));
        add(card(monitoringLabel, new Color(224, 237, 255)));
    }

    public void update(int total, int up, int down, int warning, int slaViolations, boolean monitoring) {
        totalLabel.setText("Total: " + total);
        upLabel.setText("UP: " + up);
        downLabel.setText("DOWN: " + down);
        warningLabel.setText("WARNING: " + warning);
        slaLabel.setText("SLA violations: " + slaViolations);
        monitoringLabel.setText("Monitoring: " + (monitoring ? "running" : "stopped"));
    }

    private JPanel card(JLabel label, Color color) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        panel.setBackground(color);
        panel.setBorder(javax.swing.BorderFactory.createLineBorder(UiTheme.BORDER));
        label.setForeground(UiTheme.TEXT);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        panel.add(label);
        return panel;
    }
}

