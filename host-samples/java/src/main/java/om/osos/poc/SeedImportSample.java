package om.osos.poc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import om.osos.dashboard.host.DashboardGateway;
import om.osos.dashboard.host.DashboardUser;
import om.osos.dashboard.host.OsosDashboardClient;
import om.osos.dashboard.host.OsosDashboardException;
import om.osos.dashboard.host.OsosDashboardProperties;
import om.osos.dashboard.host.SeedPackage;
import om.osos.dashboard.host.model.ConnectorType;
import om.osos.dashboard.host.model.SeedConnection;
import om.osos.dashboard.host.model.SeedImportResult;
import om.osos.dashboard.host.model.SeedNewConnection;
import om.osos.dashboard.host.model.SeedTenant;

public class SeedImportSample {

    public static void main(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String baseUrl = env("OSOS_DASHBOARD_URL", "http://localhost:5150");
        String clientId = env("OSOS_DASHBOARD_CLIENT_ID", "dash_dev");
        String clientSecret = env("OSOS_DASHBOARD_CLIENT_SECRET", "dash-dev-secret-change-me");
        Path packagePath = Path.of(args.length > 0 ? args[0] : "../seed/hr-overview.json");
        String stamp = String.valueOf(System.currentTimeMillis() / 1000);
        String tenantA = "pocjavaa" + stamp;
        String tenantB = "pocjavab" + stamp;

        OsosDashboardClient client = client(baseUrl, clientId, clientSecret, mapper);
        SeedPackage seedPackage = SeedPackage.fromFile(packagePath, mapper);
        String key = seedPackage.connectionKeys().get(0);
        String code = seedPackage.connectionCodes().get(key);

        DashboardUser admin = new DashboardUser("admin1", "admin1@test.local", "admin1", List.of("Staff"),
                List.of("TenantAdmin"), tenantA);
        Map<String, Object> dataSource = new LinkedHashMap<>();
        dataSource.put("name", "HR DB A");
        dataSource.put("code", code);
        dataSource.put("type", ConnectorType.MySql);
        dataSource.put("host", "hr-a.example.local");
        dataSource.put("port", 3306);
        dataSource.put("database", "hr");
        dataSource.put("username", "u");
        dataSource.put("password", "p");
        client.forUser(admin).createDataSource(dataSource);
        System.out.println("create data source in " + tenantA + ": ok");

        SeedImportResult result = client.importSeedPackage(seedPackage, List.of(
                new SeedTenant(tenantA, List.of(SeedConnection.existing(key, code))),
                new SeedTenant(tenantB, List.of(SeedConnection.create(key,
                        SeedNewConnection.of(code, "HR DB B", ConnectorType.MySql, "hr-b.example.local", 3306, "hr", "u", "p"))))));
        result.results().forEach(row -> System.out.println("  " + row.tenantId() + " " + row.status()
                + " dashboard=" + row.dashboardId() + " dataSources=" + row.dataSources()));

        result.results().forEach(row -> {
            DashboardUser viewer = new DashboardUser("viewer1", "viewer1@test.local", "viewer1", List.of("Staff"),
                    List.of(), row.tenantId());
            JsonNode page = client.forUser(viewer).getDashboard(row.dashboardId(), false, "HR");
            System.out.println("  viewer " + row.tenantId() + ": ok isSystemSeed=" + page.path("isSystemSeed"));
        });

        try {
            client(baseUrl, clientId, "wrong-secret", mapper).importSeedPackage(seedPackage,
                    List.of(new SeedTenant(tenantA + "x", List.of(SeedConnection.existing(key, code)))));
        } catch (OsosDashboardException e) {
            System.out.println("wrong secret: HTTP " + e.getStatus() + " " + e.getMessage());
        }

        try {
            client.importSeedPackage(seedPackage, List.of(new SeedTenant(tenantA + "y", List.of())));
        } catch (OsosDashboardException e) {
            System.out.println("missing connections: HTTP " + e.getStatus() + " " + e.getMessage());
        }
    }

    private static OsosDashboardClient client(String baseUrl, String clientId, String clientSecret, ObjectMapper mapper) {
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(baseUrl);
        properties.setClientId(clientId);
        properties.setClientSecret(clientSecret);
        return new OsosDashboardClient(new DashboardGateway(properties, mapper), null, mapper);
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
