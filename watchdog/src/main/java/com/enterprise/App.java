package com.enterprise;
//cd "C:\Users\elsez\OneDrive\Рабочий стол\java\project\watchdog"
//mvn compile exec:java

import com.enterprise.ui.WatchdogFrame;
import com.enterprise.ui.UiTheme;
import com.enterprise.service.AppLogger;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Punkt startowy aplikacji Enterprise Watchdog.
 *
 * <p>Klasa uruchamia Swing na watku Event Dispatch Thread, ustawia motyw wizualny
 * i otwiera glowne okno programu.</p>
 */
public class App {
    /*
     * Ten main jest pierwszym miejscem, ktore uruchamia Java.
     * Nie tworzymy okna bezposrednio w glownym watku, bo Swing wymaga pracy na Event Dispatch Thread.
     * SwingUtilities.invokeLater przekazuje tworzenie interfejsu do bezpiecznego watku GUI.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    // Pobieramy wyglad systemowy Windows, zeby aplikacja nie wygladala jak stary domyslny Swing.
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ex) {
                    // Jezeli systemowy wyglad nie jest dostepny, aplikacja nadal ma sie uruchomic.
                    AppLogger.warn("System look and feel is not available; default Swing theme will be used.", ex);
                }
                // UiTheme ustawia wspolne kolory, fonty i wyglad kontrolek w calej aplikacji.
                UiTheme.install();

                // WatchdogFrame to glowne okno programu: dashboard, tabela, przyciski, historia i alerty.
                WatchdogFrame frame = new WatchdogFrame();

                // Dopiero tutaj pokazujemy okno uzytkownikowi.
                frame.setVisible(true);
            }
        });
    }
}

