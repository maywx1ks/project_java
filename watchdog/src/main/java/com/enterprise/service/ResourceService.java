package com.enterprise.service;


// Serwis zarzadzajacy zasobami: zapis, odczyt, import, eksport i dane demo.
import com.enterprise.model.AlertChannel;
import com.enterprise.model.AlertConfig;
import com.enterprise.model.AssertionConfig;
import com.enterprise.model.ConnectionConfig;
import com.enterprise.model.MonitoringConfig;
import com.enterprise.model.Resource;
import com.enterprise.model.ResourceType;
import com.enterprise.repository.ResourceRepository;
import com.enterprise.storage.JdbcArchiveStorage;
import com.enterprise.storage.ResourceStorage;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Serwis odpowiedzialny za ladowanie, zapisywanie, import, eksport i dane demo zasobow.
 *
 * <p>Interfejs GUI korzysta z tego serwisu zamiast bezposrednio odpytywac CSV albo H2.</p>
 */
public class ResourceService {
    /*
     * ResourceService jest warstwa pomiedzy GUI i zapisem danych.
     * WatchdogFrame nie powinien sam wiedziec, czy dane ida do H2, CSV czy importu.
     * Dzieki temu logika zasobow jest skupiona w jednym miejscu i latwiej ja testowac.
     */
    private static final Random RANDOM = new Random();

    // Repository trzyma aktualna liste zasobow widoczna w tabeli podczas pracy programu.
    private final ResourceRepository repository;

    // ResourceStorage zostaje jako CSV import/export oraz awaryjna zgodnosc ze starsza wersja projektu.
    private final ResourceStorage resourceStorage;

    // JdbcArchiveStorage zapisuje zasoby i historie do H2, czyli glownej bazy programu.
    private final JdbcArchiveStorage jdbcArchiveStorage;

    public ResourceService(ResourceRepository repository, ResourceStorage resourceStorage, JdbcArchiveStorage jdbcArchiveStorage) {
        this.repository = repository;
        this.resourceStorage = resourceStorage;
        this.jdbcArchiveStorage = jdbcArchiveStorage;
    }

    public static ResourceService createDefault(ResourceRepository repository, JdbcArchiveStorage jdbcArchiveStorage) {
        // Domyslna konfiguracja aplikacji uzywa pliku data/resources.csv jako dodatkowego formatu wymiany.
        return new ResourceService(
                repository,
                new ResourceStorage(Paths.get("data", "resources.csv")),
                jdbcArchiveStorage);
    }

    public String initializeStorage() {
        // Jezeli baza nie jest skonfigurowana, aplikacja nadal moze dzialac na CSV.
        if (!jdbcArchiveStorage.isConfigured()) {
            return "CSV archive enabled. JDBC archive is not configured.";
        }
        try {
            // Tworzy tabele H2, jezeli jeszcze ich nie ma.
            jdbcArchiveStorage.initialize();
            AppLogger.info("JDBC archive initialized: " + jdbcArchiveStorage.getUrl());
            return "JDBC archive enabled: " + jdbcArchiveStorage.getUrl();
        } catch (Exception ex) {
            // Blad H2 nie zatrzymuje aplikacji, tylko wlacza tryb awaryjny.
            AppLogger.error("JDBC archive initialization failed", ex);
            return "JDBC archive unavailable; using CSV only.";
        }
    }

    public LoadResult loadResources() throws Exception {
        // Najpierw probujemy wczytac zasoby z H2, bo to jest aktualne glowne storage.
        List<Resource> resources = loadResourcesFromDatabase();
        if (resources.isEmpty()) {
            // Jezeli H2 jest puste, probujemy odzyskac/starsze dane z CSV.
            resources = resourceStorage.load();
            if (!resources.isEmpty()) {
                // Migracja: dane z CSV trafiaja do repozytorium i od razu sa zapisywane do H2.
                repository.replaceAll(resources);
                saveResources();
                return new LoadResult(resources.size(), true);
            }
        }
        repository.replaceAll(resources);
        return new LoadResult(resources.size(), false);
    }

    public void saveResources() throws Exception {
        // H2 jest zapisem glownym, jezeli polaczenie zostalo poprawnie uruchomione.
        if (jdbcArchiveStorage.isAvailable()) {
            jdbcArchiveStorage.saveResources(repository.findAll());
        }
        // CSV zostaje zapisany rownolegle, zeby import/export i kopia tekstowa nadal byly dostepne.
        resourceStorage.save(repository.findAll());
    }

    public void importResources(Path file) throws Exception {
        ResourceStorage selectedStorage = new ResourceStorage(file);
        repository.replaceAll(selectedStorage.load());
        saveResources();
    }

    public void exportResources(Path file) throws Exception {
        ResourceStorage selectedStorage = new ResourceStorage(file);
        selectedStorage.save(repository.findAll());
    }

    public int addDemoResources() {
        // Ta metoda obsluguje przycisk Add Demo Resources w interfejsie.
        int added = 0;
        for (Resource resource : createDemoResources()) {
            added += addIfMissing(resource);
        }
        return added;
    }

    private List<Resource> loadResourcesFromDatabase() throws Exception {
        if (!jdbcArchiveStorage.isAvailable()) {
            return Collections.emptyList();
        }
        return jdbcArchiveStorage.loadResources();
    }

    private int addIfMissing(Resource resource) {
        for (Resource existingResource : repository.findAll()) {
            if (existingResource.getName().equals(resource.getName())) {
                return 0;
            }
        }
        repository.add(resource);
        return 1;
    }

    private List<Resource> createDemoResources() {
        // batchId robi unikalne nazwy, dzieki czemu kolejne klikniecia tworza nowe dane.
        String batchId = Long.toString(System.nanoTime(), 36).toUpperCase();

        // Losowe wartosci sprawiaja, ze demo nie wyglada jak statyczna atrapa.
        int randomPort = 1024 + RANDOM.nextInt(50000);
        int fastInterval = 5 + RANDOM.nextInt(10);
        int normalInterval = 15 + RANDOM.nextInt(30);
        int timeout = 2 + RANDOM.nextInt(4);

        List<Resource> resources = new ArrayList<Resource>();
        // Dzialajacy website: dobry do pokazania statusu UP.
        resources.add(new Resource(
                "Demo Website " + batchId,
                ResourceType.WEBSITE,
                new ConnectionConfig("https://example.com", "example.com", 0),
                new MonitoringConfig(normalInterval, timeout, 99.0),
                new AssertionConfig(200, "Example Domain", 3000),
                new AlertConfig(AlertChannel.GUI, "", 0, 60)
        ));
        // Celowo zepsuty website: dobry do pokazania DOWN, historii incydentow i alertow.
        resources.add(new Resource(
                "Demo Broken Website " + batchId,
                ResourceType.WEBSITE,
                new ConnectionConfig("https://not-existing-site-" + batchId.toLowerCase() + ".example", "", 0),
                new MonitoringConfig(fastInterval, timeout, 99.0),
                new AssertionConfig(200, "", 3000),
                new AlertConfig(AlertChannel.GUI, "", 0, 60)
        ));
        // TCP monitor: sprawdza, czy mozna otworzyc socket na host:port.
        resources.add(new Resource(
                "Demo TCP DNS " + batchId,
                ResourceType.TCP,
                new ConnectionConfig("", "8.8.8.8", 53),
                new MonitoringConfig(normalInterval, timeout, 99.0),
                new AssertionConfig(0, "", 3000),
                new AlertConfig(AlertChannel.SYSTEM_LOG, "data/system-alerts.log", 0, 60)
        ));
        // UDP monitor: wysyla pakiet UDP, czesto sluzy jako przyklad zasobu sieciowego.
        resources.add(new Resource(
                "Demo UDP Probe " + batchId,
                ResourceType.UDP,
                new ConnectionConfig("", "127.0.0.1", randomPort),
                new MonitoringConfig(fastInterval, timeout, 95.0),
                new AssertionConfig(0, "", 3000),
                new AlertConfig(AlertChannel.GUI, "", 0, 60)
        ));
        // SYSTEM_PROCESS monitor: sprawdza, czy w systemie widoczny jest proces Java.
        resources.add(new Resource(
                "Demo Java Process " + batchId,
                ResourceType.SYSTEM_PROCESS,
                new ConnectionConfig("", "java", 0),
                new MonitoringConfig(normalInterval, timeout, 95.0),
                new AssertionConfig(0, "", 1000),
                new AlertConfig(AlertChannel.EMAIL, "admin@example.com", 0, 60)
        ));
        // DATABASE monitor: laczy sie przez JDBC z lokalna baza H2 i wykonuje SELECT 1.
        resources.add(new Resource(
                "Demo H2 Database " + batchId,
                ResourceType.DATABASE,
                new ConnectionConfig("jdbc:h2:file:./data/watchdog-db;AUTO_SERVER=TRUE", "", 0, "sa", ""),
                new MonitoringConfig(normalInterval, timeout, 99.5),
                new AssertionConfig(0, "SELECT 1", 1500),
                new AlertConfig(AlertChannel.GUI, "", 0, 60)
        ));
        return resources;
    }

    public static class LoadResult {
        // Ten maly obiekt zwraca do GUI nie tylko liczbe zasobow, ale tez informacje o migracji z CSV.
        private final int count;
        private final boolean migratedFromCsv;

        public LoadResult(int count, boolean migratedFromCsv) {
            this.count = count;
            this.migratedFromCsv = migratedFromCsv;
        }

        public int getCount() {
            return count;
        }

        public boolean isMigratedFromCsv() {
            return migratedFromCsv;
        }
    }
}
