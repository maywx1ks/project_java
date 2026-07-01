package com.enterprise.ui;


import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import java.awt.BorderLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Dolny pasek statusu widoczny w glownym oknie aplikacji.
 *
 * <p>Pokazuje ostatni komunikat dla uzytkownika oraz maly pasek postepu,
 * kiedy aplikacja wykonuje kontrole zasobow.</p>
 */
public class StatusBar extends JPanel {
    // Formatter okresla, jak bedzie wygladala godzina dopisana przed komunikatem.
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Etykieta przechowuje tekst widoczny po lewej stronie paska statusu.
    private final JLabel messageLabel = new JLabel("Ready");

    // Pasek postepu jest indeterminate, bo kontrola zasobu nie ma procentowego etapu wykonania.
    private final JProgressBar progressBar = new JProgressBar();

    public StatusBar() {
        // BorderLayout pozwala rozciagnac komunikat na srodek i zostawic progress bar po prawej.
        super(new BorderLayout());

        // Tlo i obramowanie sa zgodne z reszta motywu aplikacji.
        setBackground(UiTheme.PANEL);
        setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(6, 12, 6, 12)));

        // Komunikat jest mniej kontrastowy niz naglowki, bo ma byc informacja pomocnicza.
        messageLabel.setForeground(UiTheme.MUTED);

        // Indeterminate oznacza animacje bez konkretnego procentu, dobra dla operacji sieciowych.
        progressBar.setIndeterminate(true);

        // Na starcie nic sie nie wykonuje, wiec pasek postepu jest ukryty.
        progressBar.setVisible(false);

        // Staly rozmiar zapobiega skakaniu ukladu, gdy pasek pojawia sie i znika.
        progressBar.setPreferredSize(new java.awt.Dimension(120, 16));
        progressBar.setToolTipText("Shows activity while checks are running");

        // Etykieta zajmuje glowna czesc paska, a progress bar jest dosuniety do prawej.
        add(messageLabel, BorderLayout.CENTER);
        add(progressBar, BorderLayout.EAST);
    }

    /**
     * Pokazuje zwykly komunikat tekstowy z aktualna godzina.
     */
    public void showMessage(String message) {
        // Godzina pomaga zrozumiec, kiedy ostatnio wydarzyla sie dana akcja.
        messageLabel.setText(FORMATTER.format(LocalTime.now()) + "  " + message);
    }

    /**
     * Ustawia stan zajetosci paska statusu.
     *
     * <p>Metoda jest uzywana np. podczas recznego sprawdzania zasobu albo pracy monitoringu.</p>
     */
    public void setBusy(boolean busy, String message) {
        // Gdy busy=true, pasek postepu pokazuje, ze aplikacja cos robi w tle.
        progressBar.setVisible(busy);

        // Komunikat obok paska wyjasnia uzytkownikowi, co aktualnie sie dzieje.
        showMessage(message);
    }
}

