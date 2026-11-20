package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import om.osos.dashboard.host.MockDashboardServer.Recorded;
import om.osos.dashboard.host.MockDashboardServer.Reply;
import om.osos.dashboard.host.model.DashboardExportFormat;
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
import om.osos.dashboard.host.model.Status;
import om.osos.dashboard.host.model.UnshareRequest;
import om.osos.dashboard.host.model.WidgetConfig;
import om.osos.dashboard.host.model.WidgetDataRequest;
import om.osos.dashboard.host.model.WidgetRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TypedClientAreaTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private MockDashboardServer server;
    private OsosDashboardClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockDashboardServer();
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(server.baseUrl());
        properties.setClientId("client-a");
        properties.setClientSecret("secret-a");
        client = new OsosDashboardClient(new DashboardGateway(properties, mapper, HttpClient.newHttpClient()),
                request -> null, mapper)
                .forUser(new DashboardUser("u-1", null, null, List.of("ADMIN"), List.of("TenantAdmin"), "t-1"));
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private Recorded last() {
        return server.apiRequests.get(server.apiRequests.size() - 1);
    }

    private JsonNode body() throws Exception {
        return mapper.readTree(last().body());
    }

    @Nested
    class ConfigSession {

        @Test
        void requestTokenIssuesAFreshTokenForTheUser() throws Exception {
            DashboardToken first = client.requestToken();
            DashboardToken second = client.requestToken();

            assertThat(first.token()).isEqualTo("tok-1");
            assertThat(second.token()).isEqualTo("tok-2");
            assertThat(first.expiresAt()).isNotNull();
            assertThat(first.toString()).doesNotContain("tok-1");
            JsonNode sent = mapper.readTree(server.tokenRequests.get(0).body());
            assertThat(sent.path("user").path("id").asText()).isEqualTo("u-1");
            assertThat(sent.path("tenantId").asText()).isEqualTo("t-1");
        }

        @Test
        void configNeverSendsTheModuleHeader() {
            client.withModule("SALES").getConfig();
            client.withModule("SALES").getMyCapabilities();

            assertThat(server.apiRequests.get(0).pathAndQuery()).isEqualTo("/api/v1/embed/config");
            assertThat(server.apiRequests.get(0).header("X-Dashboard-Module")).isNull();
            assertThat(server.apiRequests.get(1).pathAndQuery()).isEqualTo("/api/v1/embed/me/capabilities");
        }
    }

    @Nested
    class Modules {

        @Test
        void seedModulesSendsABareArray() throws Exception {
            client.seedModules(List.of(Map.of("code", "SALES", "name", "Sales")));

            assertThat(last().method()).isEqualTo("PUT");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/modules");
            assertThat(body().isArray()).isTrue();
            assertThat(body().get(0).path("code").asText()).isEqualTo("SALES");
            assertThat(client.getModules()).isNotNull();
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/modules");
        }
    }

    @Nested
    class DataSources {

        @Test
        void createDataSourceSendsIntegerEnumsAndModuleHeader() throws Exception {
            server.api = request -> Reply.json(200, "\"ds-1\"");

            JsonNode id = client.createDataSource(
                    DataSourceRequest.postgreSql("Sales DB", "db", 5432, "sales", "reader", "pw"), "SALES");

            assertThat(id.asText()).isEqualTo("ds-1");
            assertThat(last().method()).isEqualTo("POST");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/data-sources");
            assertThat(last().header("X-Dashboard-Module")).isEqualTo("SALES");
            assertThat(last().header("Content-Type")).startsWith("application/json");
            assertThat(body().path("type").isInt()).isTrue();
            assertThat(body().path("type").asInt()).isZero();
            assertThat(body().path("sslMode").asInt()).isZero();
            assertThat(body().path("password").asText()).isEqualTo("pw");
            assertThat(DataSourceRequest.postgreSql("n", "h", 1, "d", "u", "pw").toString()).doesNotContain("pw");
        }

        @Test
        void columnsUseRequiredNameAndOptionalSchemaAndTestHasNoBody() {
            client.listDataSourceColumns("ds-1", "orders", "public");
            Recorded columns = last();
            client.testDataSource("ds-1");

            assertThat(columns.pathAndQuery()).isEqualTo("/api/v1/embed/data-sources/ds-1/columns?name=orders&schema=public");
            assertThat(last().method()).isEqualTo("POST");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/data-sources/ds-1/test");
            assertThat(last().body()).isEmpty();
        }
    }

    @Nested
    class Datasets {

        @Test
        void saveNewDatasetUsesStringFieldTypesAndIntegerEnums() throws Exception {
            DatasetRequest dataset = DatasetRequest.directSql("ORDERS", "Orders", "ds-1", "SELECT 1",
                    List.of(DatasetField.dimension("Region", "Region", FieldDataType.String),
                            DatasetField.metric("Amount", "Amount", FieldDataType.Number),
                            DatasetField.dimension("Raw", "Raw", FieldDataType.Json)));

            client.saveNewDataset(dataset);

            JsonNode sent = body();
            assertThat(last().method()).isEqualTo("POST");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-datasets/save");
            assertThat(sent.path("dataSourceType").asInt()).isEqualTo(1);
            assertThat(sent.path("status").asInt()).isEqualTo(Status.Active.code());
            assertThat(sent.path("isActive").asBoolean()).isTrue();
            assertThat(sent.path("dataSourceId").asText()).isEqualTo("ds-1");
            assertThat(sent.path("fields").get(1).path("dataType").asText()).isEqualTo("Number");
            assertThat(sent.path("fields").get(1).path("usageType").asText()).isEqualTo("Metric");
            assertThat(sent.path("fields").get(1).path("yAxis").asBoolean()).isTrue();
            assertThat(sent.path("fields").get(0).path("xAxis").asBoolean()).isTrue();
            assertThat(sent.path("fields").get(2).path("dataType").asText()).isEqualTo("JSON");
        }

        @Test
        void dropdownOptionsRepeatArrayKeysAndListUsesPaging() {
            client.getDatasetDropdownOptions("d 1", DropdownQuery.fields("Region", "Region")
                    .withSearch("g c").withPage(0, 20).withValues(List.of("GCC", "EU")));
            Recorded options = last();
            client.listDatasets(PageQuery.of(5, 10).withJsonFilter("{\"a\":1}"));

            assertThat(options.pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-datasets/d%201/dropdown-options"
                    + "?valueField=Region&labelField=Region&search=g%20c&skip=0&take=20&values=GCC&values=EU");
            assertThat(last().pathAndQuery()).isEqualTo(
                    "/api/v1/embed/dashboard-datasets?$top=5&$skip=10&$count=true&$jsonFilter=%7B%22a%22%3A1%7D");
        }
    }

    @Nested
    class Filters {

        @Test
        void createFilterSendsDropdownFilter() throws Exception {
            client.createFilter(FilterRequest.dropdown("REGION", "Region", "Region", "ds-9", "Region", "Region")
                    .withModuleScope("SALES"));

            assertThat(last().method()).isEqualTo("POST");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-filters");
            assertThat(body().path("valueType").asInt()).isEqualTo(4);
            assertThat(body().path("dateDefaultMode").asInt()).isZero();
            assertThat(body().path("dropdownDatasetId").asText()).isEqualTo("ds-9");
            assertThat(body().path("moduleScope").asText()).isEqualTo("SALES");
        }

        @Test
        void filterDropdownOptionsUsePaging() {
            client.getFilterDropdownOptions("f-1", DropdownQuery.page(10, 5));

            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-filters/f-1/dropdown-options?skip=10&take=5");
        }
    }

    @Nested
    class Hierarchies {

        @Test
        void listUsesModuleQueryAndLinksUseBothIds() {
            client.listHierarchies("GLOBAL", PageQuery.of(10, 0));
            Recorded list = last();
            client.validateDatasetHierarchyLink("ds-1", "h-1");

            assertThat(list.pathAndQuery())
                    .isEqualTo("/api/v1/embed/dashboard/semantic/hierarchies?$top=10&$skip=0&$count=true&module=GLOBAL");
            assertThat(last().pathAndQuery())
                    .isEqualTo("/api/v1/embed/dashboard/semantic/dashboard-datasets/ds-1/validate/h-1");
        }
    }

    @Nested
    class DrillPaths {

        @Test
        void listDrillPathsRequiresDashboardId() {
            client.listDrillPaths("dash-1");

            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/drillpaths?dashboardId=dash-1");
        }
    }

    @Nested
    class Metrics {

        @Test
        void metricBodiesAreWrappedOnce() throws Exception {
            client.createMetric(Map.of("code", "TOTAL", "format", 1));
            JsonNode created = body();
            client.updateMetric("m-1", Map.of("metric", Map.of("code", "TOTAL")));

            assertThat(created.path("metric").path("code").asText()).isEqualTo("TOTAL");
            assertThat(body().path("metric").path("code").asText()).isEqualTo("TOTAL");
            assertThat(body().path("metric").has("metric")).isFalse();
            assertThat(last().method()).isEqualTo("PUT");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/metrics/m-1");
        }
    }

    @Nested
    class Dashboards {

        @Test
        void createAndPublishSendTypedBodies() throws Exception {
            client.withModule("SALES").createDashboard(DashboardRequest.of("OVERVIEW", "Overview", "SALES"));
            JsonNode created = body();
            assertThat(last().header("X-Dashboard-Module")).isEqualTo("SALES");
            client.publishDashboard("d-1", PublishRequest.of("First"));

            assertThat(created.path("status").asInt()).isZero();
            assertThat(created.path("isShared").asBoolean()).isFalse();
            assertThat(created.path("code").asText()).isEqualTo("OVERVIEW");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1/publish");
            assertThat(body().path("changeNote").asText()).isEqualTo("First");
        }

        @Test
        void requiredQueryParametersAreAlwaysSent() {
            client.getDashboard("d-1", true);
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1?editMode=true");
            client.getDashboard("d-1");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1?editMode=false");
            client.compareDashboardVersions("d-1", 1, 2);
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1/versions/compare?a=1&b=2");
            client.checkDashboardNameExists("Sales overview", null);
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/validator/name/Sales%20overview");
        }

        @Test
        void shareAndUnshareUseIntegerPrincipalTypesAndDeleteCarriesABody() throws Exception {
            client.shareDashboard("d-1", ShareRequest.of(ShareEntry.role("Sales", DashboardGrant.VIEW),
                    ShareEntry.user("u-42", DashboardGrant.of(true, true, false, false, true, false))));
            JsonNode shared = body();
            client.unshareDashboard("d-1", UnshareRequest.role("Sales"));

            assertThat(shared.path("shares").get(0).path("principalType").asInt()).isEqualTo(1);
            assertThat(shared.path("shares").get(1).path("principalType").asInt()).isZero();
            assertThat(shared.path("shares").get(1).path("grant").asText()).isEqualTo("110010");
            assertThat(last().method()).isEqualTo("DELETE");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1/share");
            assertThat(last().header("Content-Type")).startsWith("application/json");
            assertThat(body().path("principalType").asInt()).isEqualTo(1);
            assertThat(body().path("principalId").asText()).isEqualTo("Sales");
        }
    }

    @Nested
    class Widgets {

        @Test
        void addWidgetWrapsTheTypedWidget() throws Exception {
            client.addWidget(WidgetRequest.raw("d-1", "By region", "BAR_VERTICAL", "ds-1",
                    WidgetConfig.of("Region", "Amount", "SUM")));

            JsonNode widget = body().path("widget");
            assertThat(body().size()).isEqualTo(1);
            assertThat(widget.path("dashboardId").asText()).isEqualTo("d-1");
            assertThat(widget.path("widgetMode").asInt()).isZero();
            assertThat(widget.hasNonNull("queryId")).isFalse();
            assertThat(widget.path("widgetConfigJson").isTextual()).isTrue();
            assertThat(mapper.readTree(widget.path("widgetConfigJson").asText()).path("aggregation").asText())
                    .isEqualTo("SUM");
        }

        @Test
        void widgetDataPostsTheRequestAndUpdateIsWrapped() throws Exception {
            client.getWidgetData("w-1", WidgetDataRequest.all());
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/widgets/w-1/data");
            assertThat(body().path("page").asInt()).isEqualTo(1);
            client.updateWidget("w-1", mapper.createObjectNode().put("title", "T"));

            assertThat(body().path("widget").path("title").asText()).isEqualTo("T");
        }
    }

    @Nested
    class Export {

        @Test
        void downloadReturnsBytesContentTypeAndFileName() {
            byte[] file = {1, 2, 3, (byte) 0xFF};
            server.api = request -> new Reply(200, "application/pdf",
                    "attachment; filename=\"x.pdf\"; filename*=UTF-8''Sales%20report.pdf", file);

            DashboardFile download = client.downloadExport("job-1");

            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/exports/job-1/download");
            assertThat(download.content()).isEqualTo(file);
            assertThat(download.contentType()).isEqualTo("application/pdf");
            assertThat(download.fileName()).isEqualTo("Sales report.pdf");
        }

        @Test
        void createExportSendsIntegerFormat() throws Exception {
            client.createExport("d-1", ExportRequest.fullDashboard(DashboardExportFormat.Pdf).withPdf("A4", "Landscape"));

            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1/exports");
            assertThat(body().path("format").asInt()).isEqualTo(1);
            assertThat(body().path("pdf").path("orientation").asText()).isEqualTo("Landscape");
        }
    }

    @Nested
    class Access {

        @Test
        void principalAccessUsesRouteNamesAndGrantLists() throws Exception {
            client.savePrincipalAccess(PrincipalType.Role, "Sales Team", PrincipalAccessRequest.of(
                    List.of(DashboardGrantEntry.view("d-1")), List.of(DatasetGrantEntry.use("ds-1"))));

            assertThat(last().method()).isEqualTo("PUT");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-access/Role/Sales%20Team");
            assertThat(body().path("dashboards").get(0).path("grant").asText()).isEqualTo("100000");
            assertThat(body().path("datasets").get(0).path("level").asInt()).isZero();
            client.getPrincipalAccess("User", "u-alice");
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-access/User/u-alice");
        }

        @Test
        void datasetAccessIsABareArray() throws Exception {
            client.saveDatasetAccess("ds-1", List.of(DatasetAccessGrant.role("Sales", DatasetAccessLevel.Use),
                    DatasetAccessGrant.user("u-42", DatasetAccessLevel.Manage).withRowRule("Region", "regions")));

            assertThat(body().isArray()).isTrue();
            assertThat(body().get(0).path("principalType").asInt()).isEqualTo(1);
            assertThat(body().get(1).path("level").asInt()).isEqualTo(1);
            assertThat(body().get(1).path("rowRuleAttribute").asText()).isEqualTo("regions");
        }
    }

    @Nested
    class HubLists {

        @Test
        void insightHubSendsTheModuleInQueryAndHeader() {
            client.getInsightHub("HR", PageQuery.of(20, 0));

            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/hub?$top=20&$skip=0&$count=true&moduleCode=HR");
            assertThat(last().header("X-Dashboard-Module")).isEqualTo("HR");
        }

        @Test
        void idsRepeatTheKeyAndAliasesMapToCatalogRoutes() {
            client.getDashboardsByIds(List.of("a", "b"));
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/ids?id=a&id=b");
            client.listDashboards(null);
            assertThat(last().pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/all?$top=50&$skip=0&$count=true");
            client.listHubDashboards("SALES", null);
            assertThat(last().header("X-Dashboard-Module")).isEqualTo("SALES");
        }
    }

    @Nested
    class Errors {

        @Test
        void dashboardErrorsKeepStatusAndBody() {
            server.api = request -> Reply.json(403, "{\"message\":\"You do not have View permission\"}");

            assertThatThrownBy(() -> client.getDashboard("d-1", false))
                    .isInstanceOf(OsosDashboardException.class)
                    .satisfies(e -> {
                        OsosDashboardException error = (OsosDashboardException) e;
                        assertThat(error.getStatus()).isEqualTo(403);
                        assertThat(error.getBodyAsString()).contains("View permission");
                        assertThat(error.getContentType()).startsWith("application/json");
                    });
        }

        @Test
        void downloadErrorsAreThrownToo() {
            server.api = request -> Reply.json(404, "{\"title\":\"NotFound\"}");

            assertThatThrownBy(() -> client.downloadExport("job-x"))
                    .isInstanceOf(OsosDashboardException.class)
                    .extracting(e -> ((OsosDashboardException) e).getStatus())
                    .isEqualTo(404);
        }
    }
}
