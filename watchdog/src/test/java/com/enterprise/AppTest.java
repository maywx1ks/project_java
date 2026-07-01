package com.enterprise;


// Testy jednostkowe sprawdzajace modele, repozytorium, checkery, H2 i SMTP.
import com.enterprise.alert.SmtpEmailSender;
import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.DefaultResourceChecker;
import com.enterprise.monitoring.HttpResourceChecker;
import com.enterprise.monitoring.JdbcResourceChecker;
import com.enterprise.monitoring.MonitoringStatus;
import com.enterprise.model.AlertChannel;
import com.enterprise.model.AlertConfig;
import com.enterprise.model.AssertionConfig;
import com.enterprise.model.ConnectionConfig;
import com.enterprise.model.MonitoringConfig;
import com.enterprise.model.Resource;
import com.enterprise.model.ResourceType;
import com.enterprise.repository.ResourceRepository;
import com.enterprise.service.ResourceService;
import com.enterprise.storage.JdbcArchiveStorage;
import com.enterprise.storage.ResourceStorage;
import org.junit.Test;

import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppTest {
    @Test
    public void createsResourceWithAllConfigs() {
        Resource resource = sampleResource("Main website", ResourceType.WEBSITE, 0);

        resource.validate();

        assertEquals("Main website", resource.getName());
        assertEquals(ResourceType.WEBSITE, resource.getType());
        assertEquals(AlertChannel.GUI, resource.getAlertConfig().getChannel());
    }

    @Test
    public void repositoryAddsResource() {
        ResourceRepository repository = new ResourceRepository();

        repository.add(sampleResource("API", ResourceType.REST_API, 0));

        assertEquals(1, repository.findAll().size());
    }

    @Test
    public void repositoryUpdatesResource() {
        ResourceRepository repository = new ResourceRepository();
        repository.add(sampleResource("Old", ResourceType.WEBSITE, 0));

        repository.update(0, sampleResource("New", ResourceType.DATABASE, 0));

        assertEquals("New", repository.findAll().get(0).getName());
        assertEquals(ResourceType.DATABASE, repository.findAll().get(0).getType());
    }

    @Test
    public void repositoryDeletesResource() {
        ResourceRepository repository = new ResourceRepository();
        repository.add(sampleResource("API", ResourceType.REST_API, 0));

        repository.delete(0);

        assertEquals(0, repository.findAll().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsEmptyName() {
        sampleResource("", ResourceType.WEBSITE, 0).validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidInterval() {
        Resource resource = sampleResource("API", ResourceType.REST_API, 0);
        resource.getMonitoringConfig().setIntervalSeconds(0);

        resource.validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidTimeout() {
        Resource resource = sampleResource("API", ResourceType.REST_API, 0);
        resource.getMonitoringConfig().setTimeoutSeconds(0);

        resource.validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidSlaTarget() {
        Resource resource = sampleResource("API", ResourceType.REST_API, 0);
        resource.getMonitoringConfig().setSlaTargetPercent(101.0);

        resource.validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidTcpPort() {
        sampleResource("TCP sensor", ResourceType.TCP, 70000).validate();
    }

    @Test
    public void defaultCheckerReportsMissingJdbcUrl() {
        DefaultResourceChecker checker = new DefaultResourceChecker();
        Resource resource = sampleResource("Database", ResourceType.DATABASE, 0);
        resource.getConnectionConfig().setUrl("");

        CheckResult result = checker.check(resource);

        assertEquals(MonitoringStatus.DOWN, result.getStatus());
    }

    @Test
    public void jdbcCheckerOpensRealH2DatabaseConnection() {
        JdbcResourceChecker checker = new JdbcResourceChecker();
        Resource resource = sampleResource("Local H2", ResourceType.DATABASE, 0);
        resource.getConnectionConfig().setUrl("jdbc:h2:mem:watchdog_checker_test;DB_CLOSE_DELAY=-1");
        resource.getConnectionConfig().setUsername("sa");
        resource.getConnectionConfig().setPassword("");
        resource.getAssertionConfig().setRequiredText("SELECT 1");
        resource.getAssertionConfig().setMaxLatencyMs(5000);

        CheckResult result = checker.check(resource);

        assertEquals(MonitoringStatus.UP, result.getStatus());
    }

    @Test
    public void jdbcCheckerRejectsInvalidSqlQuery() {
        JdbcResourceChecker checker = new JdbcResourceChecker();
        Resource resource = sampleResource("Broken SQL", ResourceType.DATABASE, 0);
        resource.getConnectionConfig().setUrl("jdbc:h2:mem:watchdog_bad_query_test;DB_CLOSE_DELAY=-1");
        resource.getConnectionConfig().setUsername("sa");
        resource.getConnectionConfig().setPassword("");
        resource.getAssertionConfig().setRequiredText("SELECT * FROM missing_table");

        CheckResult result = checker.check(resource);

        assertEquals(MonitoringStatus.DOWN, result.getStatus());
    }

    @Test
    public void jdbcArchivePersistsAndLoadsResources() throws Exception {
        JdbcArchiveStorage storage = new JdbcArchiveStorage(
                "jdbc:h2:mem:watchdog_storage_test_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1",
                "sa",
                "");
        storage.initialize();

        Resource resource = sampleResource("Persisted DB", ResourceType.DATABASE, 0);
        resource.getConnectionConfig().setUrl("jdbc:h2:mem:resource_target;DB_CLOSE_DELAY=-1");
        resource.getConnectionConfig().setUsername("sa");
        resource.getConnectionConfig().setPassword("");
        storage.saveResources(java.util.Collections.singletonList(resource));

        java.util.List<Resource> loadedResources = storage.loadResources();

        assertEquals(1, loadedResources.size());
        assertEquals("Persisted DB", loadedResources.get(0).getName());
        assertEquals(ResourceType.DATABASE, loadedResources.get(0).getType());
        assertEquals("jdbc:h2:mem:resource_target;DB_CLOSE_DELAY=-1",
                loadedResources.get(0).getConnectionConfig().getUrl());
    }

    @Test
    public void smtpSenderReportsConfigurationState() {
        SmtpEmailSender missingConfig = new SmtpEmailSender("", 587, "", "", "", false, true);
        SmtpEmailSender configured = new SmtpEmailSender(
                "smtp.example.com",
                587,
                "watchdog@example.com",
                "secret",
                "watchdog@example.com",
                false,
                true);

        assertFalse(missingConfig.isConfigured());
        assertTrue(configured.isConfigured());
    }

    @Test
    public void resourceServiceAddsRandomDemoResources() {
        ResourceRepository repository = new ResourceRepository();
        ResourceService service = new ResourceService(
                repository,
                new ResourceStorage(Paths.get("target", "test-demo-resources.csv")),
                new JdbcArchiveStorage("", "", ""));

        int firstBatch = service.addDemoResources();
        int secondBatch = service.addDemoResources();

        assertEquals(6, firstBatch);
        assertEquals(6, secondBatch);
        assertEquals(12, repository.findAll().size());
        for (Resource resource : repository.findAll()) {
            resource.validate();
        }
    }

    @Test
    public void checkerRejectsMissingUrlForHttpResource() {
        HttpResourceChecker checker = new HttpResourceChecker();
        Resource resource = sampleResource("Website", ResourceType.WEBSITE, 0);
        resource.getConnectionConfig().setUrl("");

        CheckResult result = checker.check(resource);

        assertEquals(MonitoringStatus.DOWN, result.getStatus());
    }

    private Resource sampleResource(String name, ResourceType type, int port) {
        return new Resource(
                name,
                type,
                new ConnectionConfig("https://example.com", "example.com", port),
                new MonitoringConfig(60, 5, 99.0),
                new AssertionConfig(200, "OK", 1000),
                new AlertConfig(AlertChannel.GUI, 0, 300)
        );
    }
}
