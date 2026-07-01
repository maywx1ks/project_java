package com.enterprise.service;


//Centralny logger zapisujacy wazne zdarzenia i bledy do pliku data/watchdog.log.
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

/**
 * Prosty logger aplikacji uzywany przez serwisy i kod startowy.
 *
 * <p>Zapisuje komunikaty INFO, WARN i ERROR jednoczesnie do konsoli oraz do pliku
 * {@code data/watchdog.log}, co spelnia wymaganie logowania w projekcie.</p>
 */
public final class AppLogger {
    private static final Path LOG_FILE = Paths.get("data", "watchdog.log");

    private AppLogger() {
    }

    public static void info(String message) {
        write("INFO", message, null);
    }

    public static void warn(String message, Throwable throwable) {
        write("WARN", message, throwable);
    }

    public static void error(String message, Throwable throwable) {
        write("ERROR", message, throwable);
    }

    private static synchronized void write(String level, String message, Throwable throwable) {
        String fullMessage = "[" + level + "] " + LocalDateTime.now() + " " + message;
        if (throwable != null && throwable.getMessage() != null) {
            fullMessage += " / " + throwable.getMessage();
        }
        if ("ERROR".equals(level) || "WARN".equals(level)) {
            System.err.println(fullMessage);
        } else {
            System.out.println(fullMessage);
        }
        try {
            Files.createDirectories(LOG_FILE.getParent());
            Files.write(LOG_FILE,
                    (fullMessage + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ex) {
            System.err.println("[WATCHDOG LOGGER ERROR] " + ex.getMessage());
        }
    }
}
