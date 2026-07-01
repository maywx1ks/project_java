package com.enterprise.ui;


import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.MonitoringStatus;
import com.enterprise.monitoring.SlaStatistics;
import com.enterprise.model.Resource;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

public class DashboardPanel extends JPanel {
    private Resource resource;
    private SlaStatistics statistics;
    private List<CheckResult> history = new ArrayList<CheckResult>();

    public DashboardPanel() {
        setPreferredSize(new Dimension(900, 220));
        setBackground(Color.WHITE);
    }

    public void showResource(Resource resource, SlaStatistics statistics, List<CheckResult> history) {
        this.resource = resource;
        this.statistics = statistics;
        this.history = new ArrayList<CheckResult>(history);
        repaint();
    }

    public void clear() {
        resource = null;
        statistics = null;
        history = new ArrayList<CheckResult>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (resource == null) {
                drawCentered(g, "Select a resource to see dashboard history.");
                return;
            }
            drawSummary(g);
            drawChart(g);
        } finally {
            g.dispose();
        }
    }

    private void drawSummary(Graphics2D g) {
        g.setColor(new Color(30, 30, 30));
        g.drawString(resource.getName() + " / " + resource.getType(), 16, 24);
        if (statistics == null) {
            return;
        }

        String uptime = String.format("Uptime: %.2f%%", statistics.getUptimePercent());
        String target = String.format("Target: %.2f%%", resource.getMonitoringConfig().getSlaTargetPercent());
        String average = "Average latency: " + statistics.getAverageLatencyMs() + "ms";
        String downtime = "Downtime: " + formatDuration(statistics.getDowntimeSeconds());
        String checks = "Checks: " + statistics.getTotalChecks() + " / Incidents: " + statistics.getFailedChecks();
        g.drawString(uptime + "    " + target + "    " + downtime + "    " + average + "    " + checks, 16, 48);
    }

    private void drawChart(Graphics2D g) {
        int left = 48;
        int top = 72;
        int right = getWidth() - 24;
        int bottom = getHeight() - 30;
        int width = right - left;
        int height = bottom - top;

        g.setColor(new Color(235, 235, 235));
        g.fillRect(left, top, width, height);
        g.setColor(new Color(180, 180, 180));
        g.drawRect(left, top, width, height);

        if (history.isEmpty()) {
            drawCenteredInRect(g, "No checks yet.", left, top, width, height);
            return;
        }

        long maxLatency = 1;
        for (CheckResult result : history) {
            maxLatency = Math.max(maxLatency, result.getLatencyMs());
        }
        g.setColor(new Color(80, 80, 80));
        g.drawString(maxLatency + "ms", 8, top + 12);
        g.drawString("0ms", 18, bottom);

        int count = history.size();
        int start = Math.max(0, count - 60);
        List<CheckResult> visible = history.subList(start, count);
        int visibleCount = visible.size();

        int previousX = -1;
        int previousY = -1;
        g.setStroke(new BasicStroke(2f));
        for (int i = 0; i < visibleCount; i++) {
            CheckResult result = visible.get(i);
            int x = visibleCount == 1 ? left + width / 2 : left + (i * width) / (visibleCount - 1);
            int y = bottom - (int) ((result.getLatencyMs() * height) / maxLatency);

            if (previousX >= 0) {
                g.setColor(new Color(50, 120, 210));
                g.drawLine(previousX, previousY, x, y);
            }

            g.setColor(colorFor(result.getStatus()));
            g.fillOval(x - 4, y - 4, 8, 8);
            previousX = x;
            previousY = y;
        }
    }

    private Color colorFor(MonitoringStatus status) {
        if (status == MonitoringStatus.UP) {
            return new Color(32, 150, 74);
        }
        if (status == MonitoringStatus.DOWN) {
            return new Color(210, 52, 52);
        }
        if (status == MonitoringStatus.WARNING) {
            return new Color(210, 150, 32);
        }
        return new Color(120, 120, 120);
    }

    private void drawCentered(Graphics2D g, String text) {
        drawCenteredInRect(g, text, 0, 0, getWidth(), getHeight());
    }

    private void drawCenteredInRect(Graphics2D g, String text, int x, int y, int width, int height) {
        FontMetrics metrics = g.getFontMetrics();
        int textX = x + (width - metrics.stringWidth(text)) / 2;
        int textY = y + (height + metrics.getAscent()) / 2;
        g.setColor(new Color(90, 90, 90));
        g.drawString(text, textX, textY);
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

