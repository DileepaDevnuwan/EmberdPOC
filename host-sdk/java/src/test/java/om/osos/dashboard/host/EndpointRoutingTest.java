package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EndpointRoutingTest {

    private static final Map<String, Object> BODY = Map.of("k", 1);
    private static MockDashboardServer server;
    private static OsosDashboardClient client;

    @BeforeAll
    static void start() throws Exception {
        server = new MockDashboardServer();
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(server.baseUrl());
        properties.setClientId("c");
        properties.setClientSecret("s");
        ObjectMapper mapper = new ObjectMapper();
        client = new OsosDashboardClient(new DashboardGateway(properties, mapper, HttpClient.newHttpClient()),
                request -> null, mapper).forUser(new DashboardUser("u1", null, null, List.of(), List.of("TenantAdmin"), "t1"));
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    @BeforeEach
    void reset() {
        server.reset();
    }

    static Stream<Arguments> endpoints() {
        return Stream.of(
                route("getConfig", "GET", "/api/v1/embed/config", false, false, c -> c.getConfig()),
                route("getMyCapabilities", "GET", "/api/v1/embed/me/capabilities", false, false, c -> c.getMyCapabilities()),
                route("listModules", "GET", "/api/v1/embed/modules", false, false, c -> c.listModules()),
                route("seedModules", "PUT", "/api/v1/embed/modules", false, true, c -> c.seedModules(BODY)),
                route("listDataSourceTypes", "GET", "/api/v1/embed/data-sources/types", true, false, c -> c.listDataSourceTypes("MODX")),
                route("listDataSources", "GET", "/api/v1/embed/data-sources", true, false, c -> c.listDataSources("MODX")),
                route("getDataSource", "GET", "/api/v1/embed/data-sources/p-id", true, false, c -> c.getDataSource("p-id", "MODX")),
                route("createDataSource", "POST", "/api/v1/embed/data-sources", true, true, c -> c.createDataSource(BODY, "MODX")),
                route("updateDataSource", "PUT", "/api/v1/embed/data-sources/p-id", true, true, c -> c.updateDataSource("p-id", BODY, "MODX")),
                route("deleteDataSource", "DELETE", "/api/v1/embed/data-sources/p-id", true, false, c -> c.deleteDataSource("p-id", "MODX")),
                route("testDataSourceSettings", "POST", "/api/v1/embed/data-sources/test", true, true, c -> c.testDataSourceSettings(BODY, "MODX")),
                route("testDataSource", "POST", "/api/v1/embed/data-sources/p-id/test", true, false, c -> c.testDataSource("p-id", "MODX")),
                route("listDataSourceObjects", "GET", "/api/v1/embed/data-sources/p-id/objects", true, false, c -> c.listDataSourceObjects("p-id", "MODX")),
                route("listDataSourceColumns", "GET", "/api/v1/embed/data-sources/p-id/columns", true, false, c -> c.listDataSourceColumns("p-id", "q-name", null, "MODX")),
                route("listDataSourceRelationships", "GET", "/api/v1/embed/data-sources/p-id/relationships", true, false, c -> c.listDataSourceRelationships("p-id", "MODX")),
                route("previewDataSourceObject", "POST", "/api/v1/embed/data-sources/p-id/preview", true, true, c -> c.previewDataSourceObject("p-id", BODY, "MODX")),
                route("getDataSourcePermissions", "GET", "/api/v1/embed/data-sources/p-id/permissions", true, false, c -> c.getDataSourcePermissions("p-id", "MODX")),
                route("saveDataSourcePermissions", "PUT", "/api/v1/embed/data-sources/p-id/permissions", true, true, c -> c.saveDataSourcePermissions("p-id", BODY, "MODX")),
                route("renderQueryDesign", "POST", "/api/v1/embed/data-source-queries/p-id/design/render", true, true, c -> c.renderQueryDesign("p-id", BODY, "MODX")),
                route("validateQueryFormula", "POST", "/api/v1/embed/data-source-queries/p-id/design/validate-formula", true, true, c -> c.validateQueryFormula("p-id", BODY, "MODX")),
                route("previewDataSourceQuery", "POST", "/api/v1/embed/data-source-queries/p-id/preview", true, true, c -> c.previewDataSourceQuery("p-id", BODY, "MODX")),
                route("describeDataSourceQuery", "POST", "/api/v1/embed/data-source-queries/p-id/describe", true, true, c -> c.describeDataSourceQuery("p-id", BODY, "MODX")),
                route("listDatasets", "GET", "/api/v1/embed/dashboard-datasets", true, false, c -> c.listDatasets(null, "MODX")),
                route("getDataset", "GET", "/api/v1/embed/dashboard-datasets/p-id", true, false, c -> c.getDataset("p-id", "MODX")),
                route("createDataset", "POST", "/api/v1/embed/dashboard-datasets", true, true, c -> c.createDataset(BODY, "MODX")),
                route("updateDataset", "PUT", "/api/v1/embed/dashboard-datasets/p-id", true, true, c -> c.updateDataset("p-id", BODY, "MODX")),
                route("deleteDataset", "DELETE", "/api/v1/embed/dashboard-datasets/p-id", true, false, c -> c.deleteDataset("p-id", "MODX")),
                route("detectDatasetFields", "GET", "/api/v1/embed/dashboard-datasets/p-id/detect-fields", true, false, c -> c.detectDatasetFields("p-id", "MODX")),
                route("addDatasetField", "POST", "/api/v1/embed/dashboard-datasets/p-id/fields", true, true, c -> c.addDatasetField("p-id", BODY, "MODX")),
                route("updateDatasetField", "PUT", "/api/v1/embed/dashboard-datasets/fields/p-fieldId", true, true, c -> c.updateDatasetField("p-fieldId", BODY, "MODX")),
                route("deleteDatasetField", "DELETE", "/api/v1/embed/dashboard-datasets/fields/p-fieldId", true, false, c -> c.deleteDatasetField("p-fieldId", "MODX")),
                route("saveDatasetParameters", "PUT", "/api/v1/embed/dashboard-datasets/p-id/parameters", true, true, c -> c.saveDatasetParameters("p-id", BODY, "MODX")),
                route("getDatasetDropdownValues", "GET", "/api/v1/embed/dashboard-datasets/p-id/dropdown-values", true, false, c -> c.getDatasetDropdownValues("p-id", null, null, "MODX")),
                route("getDatasetDropdownOptions", "GET", "/api/v1/embed/dashboard-datasets/p-id/dropdown-options", true, false, c -> c.getDatasetDropdownOptions("p-id", null, "MODX")),
                route("saveNewDataset", "POST", "/api/v1/embed/dashboard-datasets/save", true, true, c -> c.saveNewDataset(BODY, "MODX")),
                route("saveExistingDataset", "PUT", "/api/v1/embed/dashboard-datasets/save", true, true, c -> c.saveExistingDataset(BODY, "MODX")),
                route("previewDatasetAs", "POST", "/api/v1/embed/dashboard-datasets/p-id/preview-as", true, true, c -> c.previewDatasetAs("p-id", BODY, "MODX")),
                route("listFilters", "GET", "/api/v1/embed/dashboard-filters", true, false, c -> c.listFilters(null, null, "MODX")),
                route("getFilter", "GET", "/api/v1/embed/dashboard-filters/p-id", true, false, c -> c.getFilter("p-id", "MODX")),
                route("createFilter", "POST", "/api/v1/embed/dashboard-filters", true, true, c -> c.createFilter(BODY, "MODX")),
                route("updateFilter", "PUT", "/api/v1/embed/dashboard-filters/p-id", true, true, c -> c.updateFilter("p-id", BODY, "MODX")),
                route("deleteFilter", "DELETE", "/api/v1/embed/dashboard-filters/p-id", true, false, c -> c.deleteFilter("p-id", "MODX")),
                route("getFilterDropdownValues", "GET", "/api/v1/embed/dashboard-filters/p-id/dropdown-values", true, false, c -> c.getFilterDropdownValues("p-id", "MODX")),
                route("getFilterDropdownOptions", "GET", "/api/v1/embed/dashboard-filters/p-id/dropdown-options", true, false, c -> c.getFilterDropdownOptions("p-id", null, "MODX")),
                route("listHierarchies", "GET", "/api/v1/embed/dashboard/semantic/hierarchies", true, false, c -> c.listHierarchies(null, null, "MODX")),
                route("listActiveHierarchies", "GET", "/api/v1/embed/dashboard/semantic/hierarchies/active", true, false, c -> c.listActiveHierarchies(null, "MODX")),
                route("getHierarchy", "GET", "/api/v1/embed/dashboard/semantic/hierarchies/p-id", true, false, c -> c.getHierarchy("p-id", "MODX")),
                route("createHierarchy", "POST", "/api/v1/embed/dashboard/semantic/hierarchies", true, true, c -> c.createHierarchy(BODY, "MODX")),
                route("updateHierarchy", "PUT", "/api/v1/embed/dashboard/semantic/hierarchies/p-id", true, true, c -> c.updateHierarchy("p-id", BODY, "MODX")),
                route("deleteHierarchy", "DELETE", "/api/v1/embed/dashboard/semantic/hierarchies/p-id", true, false, c -> c.deleteHierarchy("p-id", "MODX")),
                route("getDatasetHierarchyLinkMap", "GET", "/api/v1/embed/dashboard/semantic/dashboard-datasets/p-datasetId/linkmap", true, false, c -> c.getDatasetHierarchyLinkMap("p-datasetId", "MODX")),
                route("validateDatasetHierarchyLink", "GET", "/api/v1/embed/dashboard/semantic/dashboard-datasets/p-datasetId/validate/p-hierarchyId", true, false, c -> c.validateDatasetHierarchyLink("p-datasetId", "p-hierarchyId", "MODX")),
                route("linkHierarchyToDataset", "POST", "/api/v1/embed/dashboard/semantic/dashboard-datasets/p-datasetId/hierarchylinks", true, true, c -> c.linkHierarchyToDataset("p-datasetId", BODY, "MODX")),
                route("saveHierarchyLinkAliases", "PUT", "/api/v1/embed/dashboard/semantic/hierarchylinks/p-id/aliases", true, true, c -> c.saveHierarchyLinkAliases("p-id", BODY, "MODX")),
                route("unlinkHierarchy", "DELETE", "/api/v1/embed/dashboard/semantic/hierarchylinks/p-id", true, false, c -> c.unlinkHierarchy("p-id", "MODX")),
                route("listDrillPaths", "GET", "/api/v1/embed/dashboard/drillpaths", true, false, c -> c.listDrillPaths("q-dashboardId", "MODX")),
                route("createDrillPath", "POST", "/api/v1/embed/dashboard/drillpaths", true, true, c -> c.createDrillPath(BODY, "MODX")),
                route("updateDrillPath", "PUT", "/api/v1/embed/dashboard/drillpaths/p-id", true, true, c -> c.updateDrillPath("p-id", BODY, "MODX")),
                route("deleteDrillPath", "DELETE", "/api/v1/embed/dashboard/drillpaths/p-id", true, false, c -> c.deleteDrillPath("p-id", "MODX")),
                route("listMetrics", "GET", "/api/v1/embed/dashboard/metrics", true, false, c -> c.listMetrics(null, "MODX")),
                route("getMetric", "GET", "/api/v1/embed/dashboard/metrics/p-id", true, false, c -> c.getMetric("p-id", "MODX")),
                route("createMetric", "POST", "/api/v1/embed/dashboard/metrics", true, true, c -> c.createMetric(BODY, "MODX")),
                route("updateMetric", "PUT", "/api/v1/embed/dashboard/metrics/p-id", true, true, c -> c.updateMetric("p-id", BODY, "MODX")),
                route("deleteMetric", "DELETE", "/api/v1/embed/dashboard/metrics/p-id", true, false, c -> c.deleteMetric("p-id", "MODX")),
                route("getDashboard", "GET", "/api/v1/embed/dashboard/p-id", true, false, c -> c.getDashboard("p-id", true, "MODX")),
                route("createDashboard", "POST", "/api/v1/embed/dashboard", true, true, c -> c.createDashboard(BODY, "MODX")),
                route("updateDashboard", "PUT", "/api/v1/embed/dashboard/p-id", true, true, c -> c.updateDashboard("p-id", BODY, "MODX")),
                route("deleteDashboard", "DELETE", "/api/v1/embed/dashboard/p-id", true, false, c -> c.deleteDashboard("p-id", "MODX")),
                route("cloneDashboard", "POST", "/api/v1/embed/dashboard/child", true, true, c -> c.cloneDashboard(BODY, "MODX")),
                route("saveDashboardLayout", "PUT", "/api/v1/embed/dashboard/p-id/layout", true, true, c -> c.saveDashboardLayout("p-id", BODY, "MODX")),
                route("saveDashboard", "PUT", "/api/v1/embed/dashboard/p-id/save", true, true, c -> c.saveDashboard("p-id", BODY, "MODX")),
                route("shareDashboard", "POST", "/api/v1/embed/dashboard/p-id/share", true, true, c -> c.shareDashboard("p-id", BODY, "MODX")),
                route("unshareDashboard", "DELETE", "/api/v1/embed/dashboard/p-id/share", true, true, c -> c.unshareDashboard("p-id", BODY, "MODX")),
                route("getDashboardPermissions", "GET", "/api/v1/embed/dashboard/p-id/permissions", true, false, c -> c.getDashboardPermissions("p-id", "MODX")),
                route("checkDashboardNameExists", "GET", "/api/v1/embed/dashboard/validator/name/p-name", true, false, c -> c.checkDashboardNameExists("p-name", null, "MODX")),
                route("getRequiredDatasets", "POST", "/api/v1/embed/dashboard/required-datasets", true, true, c -> c.getRequiredDatasets(BODY, "MODX")),
                route("publishDashboard", "POST", "/api/v1/embed/dashboard/p-id/publish", true, true, c -> c.publishDashboard("p-id", BODY, "MODX")),
                route("rollbackDashboard", "POST", "/api/v1/embed/dashboard/p-id/rollback", true, true, c -> c.rollbackDashboard("p-id", BODY, "MODX")),
                route("listDashboardVersions", "GET", "/api/v1/embed/dashboard/p-id/versions", true, false, c -> c.listDashboardVersions("p-id", "MODX")),
                route("compareDashboardVersions", "GET", "/api/v1/embed/dashboard/p-id/versions/compare", true, false, c -> c.compareDashboardVersions("p-id", 1, 2, "MODX")),
                route("getAssignedFilters", "GET", "/api/v1/embed/dashboard/p-id/assigned-filters", true, false, c -> c.getAssignedFilters("p-id", "MODX")),
                route("saveAssignedFilters", "PUT", "/api/v1/embed/dashboard/p-id/assigned-filters", true, true, c -> c.saveAssignedFilters("p-id", BODY, "MODX")),
                route("listChartTemplates", "GET", "/api/v1/embed/dashboard/charttemplates", true, false, c -> c.listChartTemplates("MODX")),
                route("getWidgetDataBatch", "POST", "/api/v1/embed/dashboard/widgets/data", true, true, c -> c.getWidgetDataBatch(BODY, "MODX")),
                route("addWidget", "POST", "/api/v1/embed/dashboard/widgets", true, true, c -> c.addWidget(BODY, "MODX")),
                route("updateWidget", "PUT", "/api/v1/embed/dashboard/widgets/p-id", true, true, c -> c.updateWidget("p-id", BODY, "MODX")),
                route("deleteWidget", "DELETE", "/api/v1/embed/dashboard/widgets/p-id", true, false, c -> c.deleteWidget("p-id", "MODX")),
                route("getWidgetData", "POST", "/api/v1/embed/dashboard/widgets/p-id/data", true, true, c -> c.getWidgetData("p-id", BODY, "MODX")),
                route("drillDownWidget", "POST", "/api/v1/embed/dashboard/widgets/p-id/drilldown", true, true, c -> c.drillDownWidget("p-id", BODY, "MODX")),
                route("getWidgetDrillableFields", "GET", "/api/v1/embed/dashboard/widgets/p-id/drillable-fields", true, false, c -> c.getWidgetDrillableFields("p-id", "MODX")),
                route("getWidgetHierarchyFieldMap", "GET", "/api/v1/embed/dashboard/widgets/p-id/hierarchies/p-hierarchyId/field-map", true, false, c -> c.getWidgetHierarchyFieldMap("p-id", "p-hierarchyId", "MODX")),
                route("crossDrillDownWidget", "POST", "/api/v1/embed/dashboard/widgets/p-id/crossdrilldown", true, true, c -> c.crossDrillDownWidget("p-id", BODY, "MODX")),
                route("createExport", "POST", "/api/v1/embed/dashboard/p-id/exports", true, true, c -> c.createExport("p-id", BODY, "MODX")),
                route("listMyExports", "GET", "/api/v1/embed/dashboard/exports", true, false, c -> c.listMyExports("MODX")),
                route("getExport", "GET", "/api/v1/embed/dashboard/exports/p-jobId", true, false, c -> c.getExport("p-jobId", "MODX")),
                route("downloadExport", "GET", "/api/v1/embed/dashboard/exports/p-jobId/download", true, false, c -> c.downloadExport("p-jobId", "MODX")),
                route("dismissExport", "DELETE", "/api/v1/embed/dashboard/exports/p-jobId", true, false, c -> c.dismissExport("p-jobId", "MODX")),
                route("getPrincipalAccess", "GET", "/api/v1/embed/dashboard-access/p-principalType/p-principalId", true, false, c -> c.getPrincipalAccess("p-principalType", "p-principalId", "MODX")),
                route("savePrincipalAccess", "PUT", "/api/v1/embed/dashboard-access/p-principalType/p-principalId", true, true, c -> c.savePrincipalAccess("p-principalType", "p-principalId", BODY, "MODX")),
                route("getDatasetAccess", "GET", "/api/v1/embed/dashboard-datasets/p-id/access", true, false, c -> c.getDatasetAccess("p-id", "MODX")),
                route("saveDatasetAccess", "PUT", "/api/v1/embed/dashboard-datasets/p-id/access", true, true, c -> c.saveDatasetAccess("p-id", BODY, "MODX")),
                route("listPublishedDashboards", "GET", "/api/v1/embed/dashboard", true, false, c -> c.listPublishedDashboards(null, null, "MODX")),
                route("getInsightHub", "GET", "/api/v1/embed/dashboard/hub", true, false, c -> c.getInsightHub("q-moduleCode", null, "MODX")),
                route("listAllDashboards", "GET", "/api/v1/embed/dashboard/all", true, false, c -> c.listAllDashboards(null, "MODX")),
                route("listActiveDashboards", "GET", "/api/v1/embed/dashboard/active", true, false, c -> c.listActiveDashboards("MODX")),
                route("getDashboardsByIds", "GET", "/api/v1/embed/dashboard/ids", true, false, c -> c.getDashboardsByIds(List.of("x1", "x2"), "MODX")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    void callsTheCatalogRoute(String name, String method, String path, boolean moduleHeader, boolean hasBody,
                              Consumer<OsosDashboardClient> call) {
        call.accept(client);

        assertThat(server.apiRequests).hasSize(1);
        MockDashboardServer.Recorded request = server.apiRequests.get(0);
        assertThat(request.method()).isEqualTo(method);
        assertThat(request.pathAndQuery().split("\\?")[0]).isEqualTo(path);
        assertThat(request.header("X-Dashboard-Module")).isEqualTo(moduleHeader ? "MODX" : null);
        assertThat(request.body().length > 0).isEqualTo(hasBody);
    }

    private static Arguments route(String name, String method, String path, boolean moduleHeader, boolean hasBody,
                                   Consumer<OsosDashboardClient> call) {
        return Arguments.of(name, method, path, moduleHeader, hasBody, call);
    }
}
