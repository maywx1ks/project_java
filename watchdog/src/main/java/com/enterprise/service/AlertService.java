package com.enterprise.service;


// Serwis obslugujacy logike alertow, zapis alertow, SMTP i system log.
import com.enterprise.alert.AlertCenter;
import com.enterprise.alert.AlertRecord;
import com.enterprise.alert.SmtpEmailSender;
import com.enterprise.model.AlertChannel;
import com.enterprise.model.Resource;
import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.MonitoringStatus;
import com.enterprise.storage.AlertStorage;
import com.enterprise.storage.JdbcArchiveStorage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Obsluguje decyzje o alertach oraz ich dostarczanie.
 *
 * <p>Serwis stosuje reguly opoznienia i wyciszenia, zapisuje alerty oraz wysyla
 * powiadomienia przez GUI, log systemowy albo email SMTP.</p>
 */
public class AlertService {
    /*
     * AlertService decyduje, czy awaria ma wygenerowac powiadomienie.
     * Tutaj dziala delay, suppression, zapis alertow oraz wysylka przez GUI/SYSTEM_LOG/EMAIL.
     */
    private final AlertCenter alertCenter;
    private final AlertStorage alertStorage;
    private final JdbcArchiveStorage jdbcArchiveStorage;
    private final SmtpEmailSender smtpEmailSender;

    // Pamieta, kiedy zasob pierwszy raz przeszedl w DOWN; potrzebne do alert delay.
    private final Map<Resource, Long> firstFailureAtByResource = new IdentityHashMap<Resource, Long>();

    // Pamieta, kiedy wyslano ostatni alert; potrzebne do suppression.
    private final Map<Resource, Long> lastAlertAtByResource = new IdentityHashMap<Resource, Long>();

    public AlertService(AlertCenter alertCenter, AlertStorage alertStorage,
                        JdbcArchiveStorage jdbcArchiveStorage, SmtpEmailSender smtpEmailSender) {
        this.alertCenter = alertCenter;
        this.alertStorage = alertStorage;
        this.jdbcArchiveStorage = jdbcArchiveStorage;
        this.smtpEmailSender = smtpEmailSender;
    }

    public static AlertService createDefault(JdbcArchiveStorage jdbcArchiveStorage) {
        return new AlertService(
                new AlertCenter(),
                new AlertStorage(Paths.get("data", "alerts.csv")),
                jdbcArchiveStorage,
                SmtpEmailSender.createDefault());
    }

    public void loadAlerts() throws IOException {
        alertCenter.replaceAll(alertStorage.load());
    }

    public AlertNotification processAlert(Resource resource, CheckResult result) {
        // Brak konfiguracji alertow oznacza brak powiadomienia.
        if (resource.getAlertConfig() == null) {
            return null;
        }
        // Alerty wysylamy tylko dla DOWN; przy powrocie do UP resetujemy stan awarii.
        if (result.getStatus() != MonitoringStatus.DOWN) {
            firstFailureAtByResource.remove(resource);
            return null;
        }

        long now = System.currentTimeMillis();
        Long firstFailureAt = firstFailureAtByResource.get(resource);
        if (firstFailureAt == null) {
            // Pierwsza awaria nie zawsze wysyla alert od razu, bo moze obowiazywac delay.
            firstFailureAtByResource.put(resource, now);
            firstFailureAt = now;
        }

        // Delay pozwala ignorowac bardzo krotkie, chwilowe problemy.
        long delayMs = resource.getAlertConfig().getDelaySeconds() * 1000L;
        if (now - firstFailureAt < delayMs) {
            return null;
        }

        // Suppression blokuje spam: ten sam zasob nie wysyla alertu co sekunde.
        Long lastAlertAt = lastAlertAtByResource.get(resource);
        long suppressionMs = resource.getAlertConfig().getSuppressionSeconds() * 1000L;
        if (lastAlertAt != null && now - lastAlertAt < suppressionMs) {
            return null;
        }

        lastAlertAtByResource.put(resource, now);
        return sendAlert(resource, result);
    }

    public List<AlertRecord> findAll() {
        return alertCenter.findAll();
    }

    public int size() {
        return alertCenter.size();
    }

    public void clear() throws IOException {
        alertStorage.clear();
        alertCenter.clear();
        clearRuntimeState();
    }

    public void clearRuntimeState() {
        firstFailureAtByResource.clear();
        lastAlertAtByResource.clear();
    }

    private AlertNotification sendAlert(Resource resource, CheckResult result) {
        // Kanal alertu pochodzi z konfiguracji konkretnego zasobu.
        AlertChannel channel = resource.getAlertConfig().getChannel();
        String message = "Resource DOWN: " + resource.getName() + " - " + result.getMessage();

        // Alert najpierw trafia do pamieci, CSV i H2, zeby byl widoczny w Alert Center.
        AlertRecord alert = new AlertRecord(LocalDateTime.now(), resource.getName(), channel, message);
        alertCenter.add(alert);
        saveAlert(alert);
        saveJdbcAlert(alert);

        if (channel == AlertChannel.SYSTEM_LOG) {
            // SYSTEM_LOG zapisuje alert do pliku albo do watchdog.log.
            sendSystemLogAlert(resource, message);
            return new AlertNotification(channel, message, "System log alert handled.");
        }
        if (channel == AlertChannel.EMAIL) {
            // EMAIL uzywa SMTP skonfigurowanego przez zmienne srodowiskowe.
            return new AlertNotification(channel, message, sendEmailAlert(resource, message));
        }
        // GUI oznacza komunikat w oknie aplikacji.
        return new AlertNotification(channel, message, null);
    }

    private void sendSystemLogAlert(Resource resource, String message) {
        String destination = resource.getAlertConfig().getDestination();
        if (destination == null || destination.trim().isEmpty()) {
            AppLogger.info("[WATCHDOG ALERT] " + message);
            return;
        }
        try {
            Path logPath = Paths.get(destination.trim());
            Path parent = logPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(logPath,
                    ("[WATCHDOG ALERT] " + LocalDateTime.now() + " " + message + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ex) {
            AppLogger.error("Could not write system log alert", ex);
            AppLogger.info("[WATCHDOG ALERT] " + message);
        }
    }

    private String sendEmailAlert(Resource resource, String message) {
        String destination = resource.getAlertConfig().getDestination();
        if (destination == null || destination.trim().isEmpty()) {
            // Bez adresu odbiorcy nie da sie wyslac maila, wiec zapisujemy blad do logu.
            AppLogger.error("Email destination is not configured", null);
            return "Email alert destination is not configured.";
        }
        if (!smtpEmailSender.isConfigured()) {
            // SMTP wymaga WATCHDOG_SMTP_HOST oraz WATCHDOG_SMTP_FROM.
            AppLogger.error("SMTP is not configured. Set WATCHDOG_SMTP_HOST and WATCHDOG_SMTP_FROM.", null);
            return "SMTP is not configured; email alert was not sent.";
        }
        try {
            smtpEmailSender.send(destination, "Enterprise Watchdog alert: " + resource.getName(), message);
            return "Email alert sent to " + destination + ".";
        } catch (IOException ex) {
            AppLogger.error("Could not send email alert", ex);
            return "Could not send email alert.";
        }
    }

    private void saveAlert(AlertRecord alert) {
        try {
            alertStorage.append(alert);
        } catch (IOException ex) {
            AppLogger.error("Could not store alert in CSV archive", ex);
        }
    }

    private void saveJdbcAlert(AlertRecord alert) {
        try {
            jdbcArchiveStorage.recordAlert(alert);
        } catch (Exception ex) {
            AppLogger.error("Could not store alert in JDBC archive", ex);
        }
    }

    public static class AlertNotification {
        private final AlertChannel channel;
        private final String message;
        private final String statusMessage;

        public AlertNotification(AlertChannel channel, String message, String statusMessage) {
            this.channel = channel;
            this.message = message;
            this.statusMessage = statusMessage;
        }

        public AlertChannel getChannel() {
            return channel;
        }

        public String getMessage() {
            return message;
        }

        public String getStatusMessage() {
            return statusMessage;
        }
    }
}
