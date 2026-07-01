package com.enterprise.ui;


// Okno pomocy opisujace podstawowy sposob uzycia aplikacji.
import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class AboutDialog extends JDialog {
    public AboutDialog(JFrame owner) {
        super(owner, "Help / About", true);
        buildLayout();
        setMinimumSize(new Dimension(720, 460));
        setLocationRelativeTo(owner);
    }

    private void buildLayout() {
        JTextArea text = new JTextArea();
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBackground(UiTheme.PANEL);
        text.setForeground(UiTheme.TEXT);
        text.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        text.setText(
                "Enterprise Watchdog\n\n"
                        + "Ta aplikacja monitoruje zasoby IT i oblicza statystyki SLA.\n\n"
                        + "Main workflow:\n"
                        + "1. Add resources manually or use Add Demo Resources.\n"
                        + "2. Select a resource and click Check Now for an immediate check.\n"
                        + "3. Click Start Monitoring to run periodic checks in background threads.\n"
                        + "4. Use the dashboard, SLA Report, Check History, Incidents, and Alert Center to analyze results.\n\n"
                        + "Supported resource types:\n"
                        + "- WEBSITE and REST_API: HTTP GET, status/text/latency assertions.\n"
                        + "- TCP: opens a socket to host and port.\n"
                        + "- UDP: sends a UDP packet to host and port.\n"
                        + "- DATABASE: opens a JDBC connection.\n"
                        + "- SYSTEM_PROCESS: checks whether a process is running.\n\n"
                        + "Storage:\n"
                        + "- data/watchdog-db.mv.db is the main H2 database.\n"
                        + "- watchdog_resources stores resource definitions.\n"
                        + "- watchdog_checks, watchdog_incidents, and watchdog_alerts store monitoring history.\n"
                        + "- CSV export/import remains available for moving resource lists.\n\n"
                        + "Notes:\n"
                        + "- EMAIL alerts are sent through SMTP when WATCHDOG_SMTP_* environment variables are configured.\n"
                        + "- SYSTEM_LOG alerts can write to a configured file.\n"
                        + "- Clear History resets checks, incidents, alerts, SLA statistics, and dashboard history, but keeps resources."
        );
        add(new JScrollPane(text), BorderLayout.CENTER);
    }
}
