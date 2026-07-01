package com.enterprise.ui;


import com.enterprise.config.AppConfig;
import com.enterprise.storage.JdbcArchiveStorage;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * Okno ustawien tylko do odczytu.
 *
 * <p>To okno jest przydatne podczas prezentacji, bo pokazuje skad aplikacja
 * bierze konfiguracje bazy danych, logow oraz SMTP.</p>
 */
public class SettingsDialog extends JDialog {
    // Obiekt storage zna aktualny URL bazy i informuje, czy archiwum JDBC dziala.
    private final JdbcArchiveStorage jdbcArchiveStorage;

    public SettingsDialog(JFrame owner, JdbcArchiveStorage jdbcArchiveStorage) {
        // Dialog jest modalny, wiec blokuje glowne okno do czasu zamkniecia ustawien.
        super(owner, "Settings", true);

        // Referencja do storage pozwala pokazac prawdziwa konfiguracje bazy uzywana przez aplikacje.
        this.jdbcArchiveStorage = jdbcArchiveStorage;

        // Budujemy komponenty okna zaraz po utworzeniu dialogu.
        buildLayout();

        // Minimalny rozmiar sprawia, ze tekst konfiguracji jest czytelny.
        setMinimumSize(new Dimension(720, 460));

        // Okno pojawia sie na srodku wzgledem glownej ramki aplikacji.
        setLocationRelativeTo(owner);
    }

    private void buildLayout() {
        // Panel glowny trzyma pole tekstowe z konfiguracja.
        JPanel panel = new JPanel(new BorderLayout());

        // Kolory sa pobierane z UiTheme, zeby dialog pasowal do reszty programu.
        panel.setBackground(UiTheme.PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // JTextArea jest wygodna do pokazania wielu linii konfiguracji.
        JTextArea text = new JTextArea(settingsText());

        // Uzytkownik ma tylko czytac ustawienia, nie edytowac je w tym oknie.
        text.setEditable(false);

        // Zawijanie tekstu zabezpiecza przed poziomym przewijaniem dlugich opisow.
        text.setLineWrap(true);
        text.setWrapStyleWord(true);

        // Styl pola tekstowego jest taki sam jak panelu, dzieki czemu wyglada jak opis, a nie formularz.
        text.setBackground(UiTheme.PANEL);
        text.setForeground(UiTheme.TEXT);
        text.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ScrollPane jest potrzebny, gdy tekst konfiguracji nie miesci sie w oknie.
        panel.add(new JScrollPane(text), BorderLayout.CENTER);
        add(panel, BorderLayout.CENTER);
    }

    private String settingsText() {
        // StringBuilder buduje caly tekst ustawien krok po kroku.
        StringBuilder builder = new StringBuilder();

        // Pierwsza sekcja pokazuje aktualny stan bazy danych H2/JDBC.
        builder.append("Enterprise Watchdog Settings\n\n");
        builder.append("Database\n");
        builder.append("URL: ").append(jdbcArchiveStorage.getUrl()).append('\n');
        builder.append("Available now: ").append(jdbcArchiveStorage.isAvailable()).append("\n\n");

        // Druga sekcja przypomina, gdzie aplikacja zapisuje dane lokalne.
        builder.append("Data files\n");
        builder.append("Data folder: data\n");
        builder.append("Log file: data/watchdog.log\n");
        builder.append("H2 file: data/watchdog-db.mv.db\n\n");

        // Trzecia sekcja wyjasnia, ze ustawienia moga pochodzic z pliku albo zmiennych srodowiskowych.
        builder.append("External configuration\n");
        builder.append("Config file: src/main/resources/application.properties\n");
        builder.append("Environment variables override properties values.\n\n");

        // Sekcja SMTP pokazuje, czy aplikacja ma dane potrzebne do wysylania emaili.
        builder.append("SMTP configuration\n");
        builder.append("watchdog.smtp.host / WATCHDOG_SMTP_HOST: ")
                .append(value("watchdog.smtp.host", "WATCHDOG_SMTP_HOST")).append('\n');
        builder.append("watchdog.smtp.port / WATCHDOG_SMTP_PORT: ")
                .append(value("watchdog.smtp.port", "WATCHDOG_SMTP_PORT")).append('\n');
        builder.append("watchdog.smtp.user / WATCHDOG_SMTP_USER: ")
                .append(value("watchdog.smtp.user", "WATCHDOG_SMTP_USER")).append('\n');
        builder.append("watchdog.smtp.from / WATCHDOG_SMTP_FROM: ")
                .append(value("watchdog.smtp.from", "WATCHDOG_SMTP_FROM")).append('\n');
        builder.append("watchdog.smtp.starttls / WATCHDOG_SMTP_STARTTLS: ")
                .append(value("watchdog.smtp.starttls", "WATCHDOG_SMTP_STARTTLS")).append('\n');
        builder.append("watchdog.smtp.ssl / WATCHDOG_SMTP_SSL: ")
                .append(value("watchdog.smtp.ssl", "WATCHDOG_SMTP_SSL")).append('\n');
        builder.append("WATCHDOG_SMTP_PASSWORD: ").append(passwordStatus()).append("\n\n");

        // Na koncu pokazujemy gotowy przyklad konfiguracji w PowerShell.
        builder.append("How to configure SMTP in PowerShell\n");
        builder.append("$env:WATCHDOG_SMTP_HOST=\"smtp.example.com\"\n");
        builder.append("$env:WATCHDOG_SMTP_PORT=\"587\"\n");
        builder.append("$env:WATCHDOG_SMTP_USER=\"your-login@example.com\"\n");
        builder.append("$env:WATCHDOG_SMTP_PASSWORD=\"your-app-password\"\n");
        builder.append("$env:WATCHDOG_SMTP_FROM=\"your-login@example.com\"\n");
        builder.append("$env:WATCHDOG_SMTP_STARTTLS=\"true\"\n");
        return builder.toString();
    }

    private String value(String propertyName, String environmentName) {
        // AppConfig najpierw sprawdza zmienna srodowiskowa, potem application.properties.
        String value = AppConfig.get(propertyName, environmentName, "");
        if (value == null || value.trim().isEmpty()) {
            // Czytelniejszy tekst niz pusta wartosc w oknie ustawien.
            return "not configured";
        }
        return value;
    }

    private String passwordStatus() {
        // Hasla nie pokazujemy w GUI, pokazujemy tylko czy zostalo ustawione.
        if (!AppConfig.hasSecret("watchdog.smtp.password", "WATCHDOG_SMTP_PASSWORD")) {
            return "not configured";
        }
        return "configured";
    }
}

