package com.enterprise.monitoring;


// Serwis uruchamiajacy kontrole zasobow w tle wedlug ustawionych interwalow.
import com.enterprise.model.Resource;
import com.enterprise.repository.ResourceRepository;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Uruchamia zaplanowane kontrole zasobow w tle.
 *
 * <p>Scheduler decyduje, kiedy zasob powinien zostac sprawdzony, a pula watkow
 * wykonuje kilka kontroli rownolegle.</p>
 */
public class MonitoringService {
    /*
     * MonitoringService odpowiada za automatyczne kontrole w tle.
     * GUI tylko naciska Start/Stop, a ten serwis decyduje, kiedy zasob ma byc sprawdzony.
     */
    private final ResourceRepository repository;
    private final ResourceChecker checker;
    private final MonitoringListener listener;

    // Mapa pamieta, o ktorej godzinie dany zasob ma miec nastepna kontrole.
    private final Map<Resource, Long> nextCheckAtByResource = Collections.synchronizedMap(new IdentityHashMap<Resource, Long>());

    // Zbior chroni przed uruchomieniem dwoch kontroli tego samego zasobu jednoczesnie.
    private final Set<Resource> inProgress = Collections.newSetFromMap(new IdentityHashMap<Resource, Boolean>());

    // Scheduler budzi sie co sekunde i sprawdza, czy cos jest juz do wykonania.
    private ScheduledExecutorService scheduler;

    // Workers wykonuja realne kontrole, zeby nie blokowac watku planujacego ani GUI.
    private ExecutorService workers;

    public MonitoringService(ResourceRepository repository, ResourceChecker checker, MonitoringListener listener) {
        this.repository = repository;
        this.checker = checker;
        this.listener = listener;
    }

    public synchronized void start() {
        if (isRunning()) {
            return;
        }
        // Jeden watek wystarczy do planowania, bo samo sprawdzanie robi pula workers.
        scheduler = Executors.newSingleThreadScheduledExecutor();

        // Pula watkow pozwala sprawdzac kilka zasobow rownolegle.
        workers = Executors.newFixedThreadPool(20);
        scheduler.scheduleAtFixedRate(new Runnable() {
            @Override
            public void run() {
                scheduleDueChecks();
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        // shutdownNow zatrzymuje planowanie kolejnych kontroli.
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        // Zatrzymujemy tez aktywne zadania robocze.
        if (workers != null) {
            workers.shutdownNow();
            workers = null;
        }
        synchronized (inProgress) {
            inProgress.clear();
        }
        nextCheckAtByResource.clear();
    }

    public synchronized boolean isRunning() {
        return scheduler != null && !scheduler.isShutdown();
    }

    private void scheduleDueChecks() {
        final ExecutorService currentWorkers = workers;
        if (currentWorkers == null || currentWorkers.isShutdown()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (final Resource resource : repository.findAll()) {
            // Jezeli zasob ma jeszcze czekac do nastepnego interwalu, pomijamy go w tej sekundzie.
            Long nextCheckAt = nextCheckAtByResource.get(resource);
            if (nextCheckAt != null && nextCheckAt > now) {
                continue;
            }
            synchronized (inProgress) {
                // Jezeli poprzednia kontrola tego zasobu nadal trwa, nie uruchamiamy drugiej.
                if (inProgress.contains(resource)) {
                    continue;
                }
                inProgress.add(resource);
            }
            // Interwal z konfiguracji zasobu decyduje, kiedy bedzie nastepna kontrola.
            int intervalSeconds = Math.max(1, resource.getMonitoringConfig().getIntervalSeconds());
            nextCheckAtByResource.put(resource, now + TimeUnit.SECONDS.toMillis(intervalSeconds));
            currentWorkers.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        // Checker wykonuje realna kontrole HTTP/TCP/UDP/JDBC/process.
                        CheckResult result = checker.check(resource);

                        // Listenerem jest WatchdogFrame; dostaje wynik i odswieza UI, historie i alerty.
                        listener.onCheckFinished(resource, result);
                    } finally {
                        synchronized (inProgress) {
                            // Po zakonczeniu usuwamy zasob z listy aktywnych kontroli.
                            inProgress.remove(resource);
                        }
                    }
                }
            });
        }
    }
}
