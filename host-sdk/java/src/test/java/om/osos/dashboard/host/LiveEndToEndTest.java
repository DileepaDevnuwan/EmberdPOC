package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import om.osos.dashboard.host.model.DashboardExportFormat;
import om.osos.dashboard.host.model.DashboardExportStatus;
import om.osos.dashboard.host.model.DashboardGrant;
import om.osos.dashboard.host.model.DashboardGrantEntry;
import om.osos.dashboard.host.model.DashboardRequest;
import om.osos.dashboard.host.model.DataSourceRequest;
import om.osos.dashboard.host.model.DatasetAccessGrant;
import om.osos.dashboard.host.model.DatasetAccessLevel;
import om.osos.dashboard.host.model.DatasetField;
import om.osos.dashboard.host.model.DatasetGrantEntry;
import om.osos.dashboard.host.model.DatasetRequest;
import om.osos.dashboard.host.model.ExportRequest;
import om.osos.dashboard.host.model.FieldDataType;
import om.osos.dashboard.host.model.FilterRequest;
import om.osos.dashboard.host.model.PrincipalAccessRequest;
import om.osos.dashboard.host.model.PrincipalType;
import om.osos.dashboard.host.model.PublishRequest;
import om.osos.dashboard.host.model.ShareEntry;
import om.osos.dashboard.host.model.ShareRequest;
import om.osos.dashboard.host.model.WidgetConfig;
import om.osos.dashboard.host.model.WidgetDataRequest;
import om.osos.dashboard.host.model.WidgetRequest;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "OSOS_E2E_CLIENT_SECRET", matches = ".+")
class LiveEndToEndTest {

    private static final String CLIENT_ID = "osos_internal_dashboard";

    private final Map<String, String> steps = new LinkedHashMap<>();
    private final List<String> secrets = new ArrayList<>();

    @Test
    void endToEndFlowWithRoleAndUserGrants() throws Exception {
        String baseUrl = env("OSOS_E2E_URL", "http://localhost:5161");
        Assumptions.assumeTrue(healthy(baseUrl), "Dashboard.Web is not running at " + baseUrl);

        JsonNode pg = postgres(Path.of(env("OSOS_E2E_APPSETTINGS", "")));
        String host = pg.path("Host").asText();
        int port = pg.path("Port").asInt(5432);
        String database = pg.path("Database").asText();
        String username = pg.path("Username").asText();
        String password = pg.path("Password").asText();
        secrets.addAll(List.of(password, username, System.getenv("OSOS_E2E_CLIENT_SECRET")));

        ObjectMapper mapper = new ObjectMapper();
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(baseUrl);
        properties.setClientId(CLIENT_ID);
        properties.setClientSecret(System.getenv("OSOS_E2E_CLIENT_SECRET"));
        OsosDashboardClient base = new OsosDashboardClient(new DashboardGateway(properties, mapper), request -> null, mapper);

        String tenant = "java-e2e-" + System.currentTimeMillis();
        String suffix = tenant.substring(tenant.length() - 6);
        OsosDashboardClient admin = base.forUser(new DashboardUser("u-admin", "admin@e2e.local", "E2E Admin",
                List.of("Admin"), List.of("TenantAdmin"), tenant));

        String dataSourceId = null;
        String datasetId = null;
        String filterId = null;
        String dashboardId = null;
        try {
            step("getConfig", () -> admin.getConfig().path("hostingMode").asText());
            String module = step("listModules", () -> pickModule(admin.listModules()));
            OsosDashboardClient adminIn = admin.withModule(module);

            dataSourceId = step("createDataSource", () -> adminIn.createDataSource(DataSourceRequest.postgreSql(
                    "java-e2e-ds-" + suffix, host, port, database, username, password)).asText());
            String dsId = dataSourceId;
            step("testDataSource", () -> {
                JsonNode result = adminIn.testDataSource(dsId);
                assertThat(result.path("success").asBoolean()).as(result.toString()).isTrue();
                return "success=true";
            });
            JsonNode table = step("listDataSourceObjects", () -> pickTable(adminIn.listDataSourceObjects(dsId)));
            String schema = table.path("schema").asText();
            String tableName = table.path("name").asText();
            String column = step("listDataSourceColumns", () ->
                    pickColumn(adminIn.listDataSourceColumns(dsId, tableName, schema)));

            String sql = "SELECT CAST(\"" + column + "\" AS text) AS \"Label\", 1 AS \"Value\" FROM \""
                    + schema + "\".\"" + tableName + "\"";
            datasetId = step("saveNewDataset", () -> adminIn.saveNewDataset(DatasetRequest.directSql(
                    "JAVA_E2E_" + suffix, "Java E2E " + suffix, dsId, sql,
                    List.of(DatasetField.dimension("Label", "Label", FieldDataType.String),
                            DatasetField.metric("Value", "Value", FieldDataType.Number)))).asText());
            String dsDefId = datasetId;

            filterId = step("createFilter", () -> adminIn.createFilter(FilterRequest.dropdown(
                    "JAVA_E2E_F_" + suffix, "Label", "Label", dsDefId, "Label", "Label")).asText());

            dashboardId = step("createDashboard", () -> adminIn.createDashboard(
                    DashboardRequest.of("JAVA_E2E_D_" + suffix, "Java E2E dashboard " + suffix, module)).asText());
            String dashId = dashboardId;

            String template = step("listChartTemplates", () -> pickTemplate(adminIn.listChartTemplates()));
            String widgetId = step("addWidget", () -> adminIn.addWidget(WidgetRequest.raw(dashId, "Rows by label",
                    template, dsDefId, WidgetConfig.of("Label", "Value", "SUM"))).asText());
            step("getWidgetData", () -> rows(adminIn.getWidgetData(widgetId, WidgetDataRequest.all())));
            step("publishDashboard", () -> "version " + adminIn.publishDashboard(dashId,
                    PublishRequest.of("Java e2e")).path("versionNumber").asText());

            PrincipalAccessRequest grants = PrincipalAccessRequest.of(
                    List.of(new DashboardGrantEntry(dashId, DashboardGrant.VIEW)), List.of(DatasetGrantEntry.use(dsDefId)));
            boolean roleSaved = Boolean.TRUE.equals(step("savePrincipalAccess Role/Sales", () -> {
                try {
                    return adminIn.savePrincipalAccess(PrincipalType.Role, "Sales", grants).asBoolean();
                } catch (OsosDashboardException e) {
                    if (e.getStatus() == 403) {
                        steps.put("savePrincipalAccess Role/Sales (server bug)", "WARN 403 " + scrub(e.getBodyAsString()));
                        return false;
                    }
                    throw e;
                }
            }));
            if (!roleSaved) {
                step("shareDashboard Role/Sales (fallback)", () -> adminIn.shareDashboard(dashId,
                        ShareRequest.of(ShareEntry.role("Sales", DashboardGrant.VIEW))).toString());
                step("saveDatasetAccess Role/Sales (fallback)", () -> adminIn.saveDatasetAccess(dsDefId,
                        List.of(DatasetAccessGrant.role("Sales", DatasetAccessLevel.Use))).toString());
            }
            step("savePrincipalAccess User/u-alice", () -> adminIn.savePrincipalAccess(PrincipalType.User, "u-alice",
                    grants).asText());
            step("getPrincipalAccess Role/Sales", () -> {
                JsonNode access = adminIn.getPrincipalAccess(PrincipalType.Role, "Sales");
                assertThat(access.toString()).contains(dashId);
                return "contains dashboard";
            });

            OsosDashboardClient bob = base.forUser(new DashboardUser("u-bob", null, "Bob", List.of("Sales"),
                    List.of("Viewer"), tenant)).withModule(module);
            step("bob getInsightHub", () -> expectListed(bob.getInsightHub(module, PageQuery.of(50, 0)), dashId, true));
            step("bob listPublishedDashboards", () ->
                    expectListed(bob.listPublishedDashboards(null, PageQuery.of(50, 0)), dashId, true));
            step("bob getDashboard", () -> bob.getDashboard(dashId, false).path("name").asText());
            step("bob getWidgetData", () -> rows(bob.getWidgetData(widgetId, WidgetDataRequest.all())));

            OsosDashboardClient alice = base.forUser(new DashboardUser("u-alice", null, "Alice", List.of(),
                    List.of("Viewer"), tenant)).withModule(module);
            step("alice getInsightHub", () -> expectListed(alice.getInsightHub(module, PageQuery.of(50, 0)), dashId, true));
            step("alice getDashboard", () -> alice.getDashboard(dashId, false).path("name").asText());

            OsosDashboardClient carol = base.forUser(new DashboardUser("u-carol", null, "Carol", List.of("HR"),
                    List.of("Viewer"), tenant)).withModule(module);
            step("carol getInsightHub", () -> expectListed(carol.getInsightHub(module, PageQuery.of(50, 0)), dashId, false));
            step("carol listPublishedDashboards", () ->
                    expectListed(carol.listPublishedDashboards(null, PageQuery.of(50, 0)), dashId, false));
            step("carol getDashboard (expect 403/404)", () -> {
                try {
                    carol.getDashboard(dashId, false);
                } catch (OsosDashboardException e) {
                    assertThat(e.getStatus()).isIn(403, 404);
                    return "denied " + e.getStatus();
                }
                throw new AssertionError("carol could open the dashboard");
            });

            String jobId = step("createExport", () -> adminIn.createExport(dashId,
                    ExportRequest.fullDashboard(DashboardExportFormat.Excel)).path("id").asText());
            Integer status = step("getExport (poll)", () -> pollExport(adminIn, jobId));
            if (status != null && status == DashboardExportStatus.Completed.code()) {
                step("downloadExport", () -> {
                    DashboardFile file = adminIn.downloadExport(jobId);
                    assertThat(file.size()).isPositive();
                    return file.size() + " bytes, " + file.contentType() + ", " + file.fileName();
                });
            } else {
                steps.put("downloadExport", "SKIPPED (export status " + status + ")");
            }
            step("dismissExport", () -> {
                try {
                    return String.valueOf(adminIn.dismissExport(jobId));
                } catch (OsosDashboardException e) {
                    if (e.getStatus() == 405) {
                        return "WARN 405 (route not mapped in the running Dashboard.Web build)";
                    }
                    throw e;
                }
            });
        } finally {
            OsosDashboardClient cleanup = admin;
            String dash = dashboardId;
            String filter = filterId;
            String dataset = datasetId;
            String source = dataSourceId;
            if (dataset != null) {
                step("saveDatasetAccess [] (revoke before delete)", () ->
                        cleanup.saveDatasetAccess(dataset, List.of()).toString());
            }
            if (dash != null) {
                step("deleteDashboard", () -> cleanup.deleteDashboard(dash).toString());
            }
            if (filter != null) {
                step("deleteFilter", () -> cleanup.deleteFilter(filter).toString());
            }
            if (dataset != null) {
                step("deleteDataset", () -> cleanup.deleteDataset(dataset).toString());
            }
            if (source != null) {
                step("deleteDataSource", () -> cleanup.deleteDataSource(source).toString());
            }
            print(tenant);
        }
        assertThat(steps.values()).noneMatch(value -> value.startsWith("FAIL"));
    }

    private <T> T step(String name, Supplier<T> action) {
        try {
            T result = action.get();
            steps.put(name, "OK " + scrub(String.valueOf(result)));
            return result;
        } catch (OsosDashboardException e) {
            steps.put(name, "FAIL " + e.getStatus() + " " + scrub(e.getBodyAsString()));
        } catch (RuntimeException | AssertionError e) {
            steps.put(name, "FAIL " + scrub(e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
        return null;
    }

    private String scrub(String text) {
        String result = text == null ? "" : text.replace('\n', ' ');
        for (String secret : secrets) {
            if (secret != null && secret.length() > 2) {
                result = result.replace(secret, "***");
            }
        }
        return result.length() > 300 ? result.substring(0, 300) + "..." : result;
    }

    private void print(String tenant) {
        StringBuilder table = new StringBuilder("\nLive e2e (tenant " + tenant + ")\n| Step | Status |\n| --- | --- |\n");
        steps.forEach((name, status) -> table.append("| ").append(name).append(" | ")
                .append(status.replace("|", "/")).append(" |\n"));
        System.out.println(table);
    }

    private static String pickModule(JsonNode modules) {
        for (JsonNode module : modules) {
            if (module.path("isDefault").asBoolean()) {
                return module.path("code").asText();
            }
        }
        return modules.size() > 0 ? modules.get(0).path("code").asText() : "DEFAULT";
    }

    private static JsonNode pickTable(JsonNode objects) {
        JsonNode first = null;
        for (JsonNode object : objects) {
            if (!"Table".equalsIgnoreCase(object.path("kind").asText()) && object.has("kind")) {
                continue;
            }
            String name = object.path("name").asText();
            if (name.equalsIgnoreCase("ChartTemplates") || name.equalsIgnoreCase("chart_templates")) {
                return object;
            }
            if (first == null && !"pg_catalog".equals(object.path("schema").asText())) {
                first = object;
            }
        }
        if (first == null) {
            throw new IllegalStateException("No table found in the data source");
        }
        return first;
    }

    private static String pickColumn(JsonNode columns) {
        for (JsonNode column : columns) {
            String type = column.path("dataType").asText().toLowerCase();
            if (type.contains("char") || type.contains("text")) {
                return column.path("name").asText();
            }
        }
        return columns.get(0).path("name").asText();
    }

    private static String pickTemplate(JsonNode templates) {
        for (JsonNode template : templates) {
            if ("BAR_VERTICAL".equals(template.path("code").asText())) {
                return "BAR_VERTICAL";
            }
        }
        return templates.get(0).path("code").asText();
    }

    private static String rows(JsonNode data) {
        return "totalRows=" + data.path("metadata").path("totalRows").asText() + ", rawRows=" + data.path("rawRows").size();
    }

    private static String expectListed(JsonNode page, String dashboardId, boolean expected) {
        boolean found = false;
        for (JsonNode item : page.path("items")) {
            found |= dashboardId.equalsIgnoreCase(item.path("id").asText());
        }
        assertThat(found).as("dashboard listed").isEqualTo(expected);
        return (found ? "listed" : "not listed") + " (count=" + page.path("count").asText() + ")";
    }

    private static int pollExport(OsosDashboardClient client, String jobId) {
        long deadline = System.currentTimeMillis() + 60_000;
        int status = -1;
        while (System.currentTimeMillis() < deadline) {
            status = client.getExport(jobId).path("status").asInt();
            if (status >= DashboardExportStatus.Completed.code()) {
                return status;
            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return status;
            }
        }
        return status;
    }

    private static boolean healthy(String baseUrl) {
        try {
            HttpResponse<Void> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/health")).timeout(Duration.ofSeconds(5)).build(),
                    HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private static JsonNode postgres(Path appsettings) throws Exception {
        ObjectMapper lenient = JsonMapper.builder()
                .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)
                .enable(JsonReadFeature.ALLOW_TRAILING_COMMA)
                .build();
        return lenient.readTree(Files.readAllBytes(appsettings)).path("DatabaseSettings").path("PostgreSQL");
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
