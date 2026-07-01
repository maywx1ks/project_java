package com.enterprise.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Czyta zewnetrzna konfiguracje aplikacji.
 *
 * <p>Kolejnosc jest taka: najpierw zmienna srodowiskowa, potem
 * {@code application.properties}, a na koncu wartosc domyslna przekazana w kodzie.
 * Dzieki temu w projekcie widac standardowa konfiguracje przez plik properties,
 * ale nadal mozna szybko nadpisac ustawienia z poziomu Windows PowerShell.</p>
 */
public final class AppConfig {
    private static final Properties PROPERTIES = loadProperties();

    private AppConfig() {
    }

    public static String get(String propertyName, String environmentName, String defaultValue) {
        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.trim().isEmpty()) {
            return environmentValue.trim();
        }
        String propertyValue = PROPERTIES.getProperty(propertyName);
        if (propertyValue != null && !propertyValue.trim().isEmpty()) {
            return propertyValue.trim();
        }
        return defaultValue;
    }

    public static int getInt(String propertyName, String environmentName, int defaultValue) {
        String value = get(propertyName, environmentName, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String propertyName, String environmentName, boolean defaultValue) {
        String value = get(propertyName, environmentName, String.valueOf(defaultValue));
        return Boolean.parseBoolean(value.trim());
    }

    public static boolean hasSecret(String propertyName, String environmentName) {
        String value = get(propertyName, environmentName, "");
        return !value.trim().isEmpty();
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream inputStream = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (inputStream != null) {
                properties.load(inputStream);
            }
        } catch (IOException ex) {
            // Aplikacja nadal moze dzialac na zmiennych srodowiskowych i wartosciach domyslnych.
            System.err.println("[WARN] Could not read application.properties: " + ex.getMessage());
        }
        return properties;
    }
}
