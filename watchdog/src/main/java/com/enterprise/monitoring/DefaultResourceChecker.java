package com.enterprise.monitoring;


//  Router wybierajacy odpowiedni checker na podstawie typu zasobu.
import com.enterprise.model.Resource;
import com.enterprise.model.ResourceType;

public class DefaultResourceChecker implements ResourceChecker {
    /*
     * Ten checker jest "routerem".
     * Nie sprawdza zasobu sam, tylko wybiera specjalistyczny checker wedlug ResourceType.
     */
    private final ResourceChecker httpChecker = new HttpResourceChecker();
    private final ResourceChecker tcpChecker = new TcpResourceChecker();
    private final ResourceChecker udpChecker = new UdpResourceChecker();
    private final ResourceChecker systemProcessChecker = new SystemProcessChecker();
    private final ResourceChecker jdbcChecker = new JdbcResourceChecker();

    @Override
    public CheckResult check(Resource resource) {
        // WEBSITE i REST_API dzialaja przez HTTP GET.
        if (resource.getType() == ResourceType.WEBSITE || resource.getType() == ResourceType.REST_API) {
            return httpChecker.check(resource);
        }
        // TCP sprawdza otwarcie polaczenia socketowego z hostem i portem.
        if (resource.getType() == ResourceType.TCP) {
            return tcpChecker.check(resource);
        }
        // UDP wysyla pakiet UDP do hosta i portu.
        if (resource.getType() == ResourceType.UDP) {
            return udpChecker.check(resource);
        }
        // SYSTEM_PROCESS sprawdza liste procesow systemowych.
        if (resource.getType() == ResourceType.SYSTEM_PROCESS) {
            return systemProcessChecker.check(resource);
        }
        // DATABASE uzywa JDBC i moze wykonac query zapisane w assertionConfig.requiredText.
        if (resource.getType() == ResourceType.DATABASE) {
            return jdbcChecker.check(resource);
        }
        // Zabezpieczenie na przyszlosc, gdyby dodano nowy typ bez checkera.
        return new CheckResult(MonitoringStatus.WARNING, 0, "Unknown resource type.", java.time.LocalDateTime.now());
    }
}

