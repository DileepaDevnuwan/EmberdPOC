package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

public abstract class DashboardEndpoints {

    protected abstract JsonNode call(String method, String path, QueryString query, Object body, String moduleHeader);

    protected abstract DashboardFile download(String path, String moduleHeader);

    protected abstract String defaultModule();

    protected abstract Object wrap(String key, Object body);

    protected String moduleOr(String fallback) {
        String module = defaultModule();
        return module == null || module.isBlank() ? fallback : module;
    }

    protected static String segment(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Route parameter is required");
        }
        return PageQuery.encode(value);
    }

    public JsonNode getConfig() {
        String moduleHeader = null;
        return call("GET", "config", QueryString.create(), null, moduleHeader);
    }

    public JsonNode getMyCapabilities() {
        String moduleHeader = null;
        return call("GET", "me/capabilities", QueryString.create(), null, moduleHeader);
    }

    public JsonNode listModules() {
        String moduleHeader = null;
        return call("GET", "modules", QueryString.create(), null, moduleHeader);
    }

    public JsonNode seedModules(Object body) {
        String moduleHeader = null;
        return call("PUT", "modules", QueryString.create(), body, moduleHeader);
    }

    public JsonNode listDataSourceTypes() {
        return listDataSourceTypes(defaultModule());
    }

    public JsonNode listDataSourceTypes(String moduleHeader) {
        return call("GET", "data-sources/types", QueryString.create(), null, moduleHeader);
    }

    public JsonNode listDataSources() {
        return listDataSources(defaultModule());
    }

    public JsonNode listDataSources(String moduleHeader) {
        return call("GET", "data-sources", QueryString.create(), null, moduleHeader);
    }

    public JsonNode getDataSource(String id) {
        return getDataSource(id, defaultModule());
    }

    public JsonNode getDataSource(String id, String moduleHeader) {
        return call("GET", "data-sources/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode createDataSource(Object body) {
        return createDataSource(body, defaultModule());
    }

    public JsonNode createDataSource(Object body, String moduleHeader) {
        return call("POST", "data-sources", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateDataSource(String id, Object body) {
        return updateDataSource(id, body, defaultModule());
    }

    public JsonNode updateDataSource(String id, Object body, String moduleHeader) {
        return call("PUT", "data-sources/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteDataSource(String id) {
        return deleteDataSource(id, defaultModule());
    }

    public JsonNode deleteDataSource(String id, String moduleHeader) {
        return call("DELETE", "data-sources/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode testDataSourceSettings(Object body) {
        return testDataSourceSettings(body, defaultModule());
    }

    public JsonNode testDataSourceSettings(Object body, String moduleHeader) {
        return call("POST", "data-sources/test", QueryString.create(), body, moduleHeader);
    }

    public JsonNode testDataSource(String id) {
        return testDataSource(id, defaultModule());
    }

    public JsonNode testDataSource(String id, String moduleHeader) {
        return call("POST", "data-sources/" + segment(id) + "/test", QueryString.create(), null, moduleHeader);
    }

    public JsonNode listDataSourceObjects(String id) {
        return listDataSourceObjects(id, defaultModule());
    }

    public JsonNode listDataSourceObjects(String id, String moduleHeader) {
        return call("GET", "data-sources/" + segment(id) + "/objects", QueryString.create(), null, moduleHeader);
    }

    public JsonNode listDataSourceColumns(String id, String name, String schema) {
        return listDataSourceColumns(id, name, schema, defaultModule());
    }

    public JsonNode listDataSourceColumns(String id, String name, String schema, String moduleHeader) {
        return call("GET", "data-sources/" + segment(id) + "/columns",
                QueryString.create().add("name", name).add("schema", schema), null, moduleHeader);
    }

    public JsonNode listDataSourceRelationships(String id) {
        return listDataSourceRelationships(id, defaultModule());
    }

    public JsonNode listDataSourceRelationships(String id, String moduleHeader) {
        return call("GET", "data-sources/" + segment(id) + "/relationships", QueryString.create(), null, moduleHeader);
    }

    public JsonNode previewDataSourceObject(String id, Object body) {
        return previewDataSourceObject(id, body, defaultModule());
    }

    public JsonNode previewDataSourceObject(String id, Object body, String moduleHeader) {
        return call("POST", "data-sources/" + segment(id) + "/preview", QueryString.create(), body, moduleHeader);
    }

    public JsonNode getDataSourcePermissions(String id) {
        return getDataSourcePermissions(id, defaultModule());
    }

    public JsonNode getDataSourcePermissions(String id, String moduleHeader) {
        return call("GET", "data-sources/" + segment(id) + "/permissions", QueryString.create(), null, moduleHeader);
    }

    public JsonNode saveDataSourcePermissions(String id, Object body) {
        return saveDataSourcePermissions(id, body, defaultModule());
    }

    public JsonNode saveDataSourcePermissions(String id, Object body, String moduleHeader) {
        return call("PUT", "data-sources/" + segment(id) + "/permissions", QueryString.create(), body, moduleHeader);
    }

    public JsonNode renderQueryDesign(String id, Object body) {
        return renderQueryDesign(id, body, defaultModule());
    }

    public JsonNode renderQueryDesign(String id, Object body, String moduleHeader) {
        return call("POST", "data-source-queries/" + segment(id) + "/design/render",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode validateQueryFormula(String id, Object body) {
        return validateQueryFormula(id, body, defaultModule());
    }

    public JsonNode validateQueryFormula(String id, Object body, String moduleHeader) {
        return call("POST", "data-source-queries/" + segment(id) + "/design/validate-formula",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode previewDataSourceQuery(String id, Object body) {
        return previewDataSourceQuery(id, body, defaultModule());
    }

    public JsonNode previewDataSourceQuery(String id, Object body, String moduleHeader) {
        return call("POST", "data-source-queries/" + segment(id) + "/preview",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode describeDataSourceQuery(String id, Object body) {
        return describeDataSourceQuery(id, body, defaultModule());
    }

    public JsonNode describeDataSourceQuery(String id, Object body, String moduleHeader) {
        return call("POST", "data-source-queries/" + segment(id) + "/describe",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode listDatasets(PageQuery page) {
        return listDatasets(page, defaultModule());
    }

    public JsonNode listDatasets(PageQuery page, String moduleHeader) {
        return call("GET", "dashboard-datasets", QueryString.create().page(page), null, moduleHeader);
    }

    public JsonNode getDataset(String id) {
        return getDataset(id, defaultModule());
    }

    public JsonNode getDataset(String id, String moduleHeader) {
        return call("GET", "dashboard-datasets/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode createDataset(Object body) {
        return createDataset(body, defaultModule());
    }

    public JsonNode createDataset(Object body, String moduleHeader) {
        return call("POST", "dashboard-datasets", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateDataset(String id, Object body) {
        return updateDataset(id, body, defaultModule());
    }

    public JsonNode updateDataset(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard-datasets/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteDataset(String id) {
        return deleteDataset(id, defaultModule());
    }

    public JsonNode deleteDataset(String id, String moduleHeader) {
        return call("DELETE", "dashboard-datasets/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode detectDatasetFields(String id) {
        return detectDatasetFields(id, defaultModule());
    }

    public JsonNode detectDatasetFields(String id, String moduleHeader) {
        return call("GET", "dashboard-datasets/" + segment(id) + "/detect-fields",
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode addDatasetField(String id, Object body) {
        return addDatasetField(id, body, defaultModule());
    }

    public JsonNode addDatasetField(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard-datasets/" + segment(id) + "/fields", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateDatasetField(String fieldId, Object body) {
        return updateDatasetField(fieldId, body, defaultModule());
    }

    public JsonNode updateDatasetField(String fieldId, Object body, String moduleHeader) {
        return call("PUT", "dashboard-datasets/fields/" + segment(fieldId), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteDatasetField(String fieldId) {
        return deleteDatasetField(fieldId, defaultModule());
    }

    public JsonNode deleteDatasetField(String fieldId, String moduleHeader) {
        return call("DELETE", "dashboard-datasets/fields/" + segment(fieldId),
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode saveDatasetParameters(String id, Object body) {
        return saveDatasetParameters(id, body, defaultModule());
    }

    public JsonNode saveDatasetParameters(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard-datasets/" + segment(id) + "/parameters",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode getDatasetDropdownValues(String id, String valueField, String labelField) {
        return getDatasetDropdownValues(id, valueField, labelField, defaultModule());
    }

    public JsonNode getDatasetDropdownValues(String id, String valueField, String labelField, String moduleHeader) {
        return call("GET", "dashboard-datasets/" + segment(id) + "/dropdown-values",
                QueryString.create().add("valueField", valueField).add("labelField", labelField), null, moduleHeader);
    }

    public JsonNode getDatasetDropdownOptions(String id, DropdownQuery options) {
        return getDatasetDropdownOptions(id, options, defaultModule());
    }

    public JsonNode getDatasetDropdownOptions(String id, DropdownQuery options, String moduleHeader) {
        return call("GET", "dashboard-datasets/" + segment(id) + "/dropdown-options",
                QueryString.create().dropdown(options), null, moduleHeader);
    }

    public JsonNode saveNewDataset(Object body) {
        return saveNewDataset(body, defaultModule());
    }

    public JsonNode saveNewDataset(Object body, String moduleHeader) {
        return call("POST", "dashboard-datasets/save", QueryString.create(), body, moduleHeader);
    }

    public JsonNode saveExistingDataset(Object body) {
        return saveExistingDataset(body, defaultModule());
    }

    public JsonNode saveExistingDataset(Object body, String moduleHeader) {
        return call("PUT", "dashboard-datasets/save", QueryString.create(), body, moduleHeader);
    }

    public JsonNode previewDatasetAs(String id, Object body) {
        return previewDatasetAs(id, body, defaultModule());
    }

    public JsonNode previewDatasetAs(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard-datasets/" + segment(id) + "/preview-as",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode listFilters(String moduleScope, PageQuery page) {
        return listFilters(moduleScope, page, defaultModule());
    }

    public JsonNode listFilters(String moduleScope, PageQuery page, String moduleHeader) {
        return call("GET", "dashboard-filters",
                QueryString.create().page(page).add("moduleScope", moduleScope), null, moduleHeader);
    }

    public JsonNode getFilter(String id) {
        return getFilter(id, defaultModule());
    }

    public JsonNode getFilter(String id, String moduleHeader) {
        return call("GET", "dashboard-filters/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode createFilter(Object body) {
        return createFilter(body, defaultModule());
    }

    public JsonNode createFilter(Object body, String moduleHeader) {
        return call("POST", "dashboard-filters", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateFilter(String id, Object body) {
        return updateFilter(id, body, defaultModule());
    }

    public JsonNode updateFilter(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard-filters/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteFilter(String id) {
        return deleteFilter(id, defaultModule());
    }

    public JsonNode deleteFilter(String id, String moduleHeader) {
        return call("DELETE", "dashboard-filters/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode getFilterDropdownValues(String id) {
        return getFilterDropdownValues(id, defaultModule());
    }

    public JsonNode getFilterDropdownValues(String id, String moduleHeader) {
        return call("GET", "dashboard-filters/" + segment(id) + "/dropdown-values",
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode getFilterDropdownOptions(String id, DropdownQuery options) {
        return getFilterDropdownOptions(id, options, defaultModule());
    }

    public JsonNode getFilterDropdownOptions(String id, DropdownQuery options, String moduleHeader) {
        return call("GET", "dashboard-filters/" + segment(id) + "/dropdown-options",
                QueryString.create().dropdown(options), null, moduleHeader);
    }

    public JsonNode listHierarchies(String module, PageQuery page) {
        return listHierarchies(module, page, defaultModule());
    }

    public JsonNode listHierarchies(String module, PageQuery page, String moduleHeader) {
        return call("GET", "dashboard/semantic/hierarchies",
                QueryString.create().page(page).add("module", module), null, moduleHeader);
    }

    public JsonNode listActiveHierarchies(String module) {
        return listActiveHierarchies(module, defaultModule());
    }

    public JsonNode listActiveHierarchies(String module, String moduleHeader) {
        return call("GET", "dashboard/semantic/hierarchies/active",
                QueryString.create().add("module", module), null, moduleHeader);
    }

    public JsonNode getHierarchy(String id) {
        return getHierarchy(id, defaultModule());
    }

    public JsonNode getHierarchy(String id, String moduleHeader) {
        return call("GET", "dashboard/semantic/hierarchies/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode createHierarchy(Object body) {
        return createHierarchy(body, defaultModule());
    }

    public JsonNode createHierarchy(Object body, String moduleHeader) {
        return call("POST", "dashboard/semantic/hierarchies", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateHierarchy(String id, Object body) {
        return updateHierarchy(id, body, defaultModule());
    }

    public JsonNode updateHierarchy(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/semantic/hierarchies/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteHierarchy(String id) {
        return deleteHierarchy(id, defaultModule());
    }

    public JsonNode deleteHierarchy(String id, String moduleHeader) {
        return call("DELETE", "dashboard/semantic/hierarchies/" + segment(id),
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode getDatasetHierarchyLinkMap(String datasetId) {
        return getDatasetHierarchyLinkMap(datasetId, defaultModule());
    }

    public JsonNode getDatasetHierarchyLinkMap(String datasetId, String moduleHeader) {
        return call("GET", "dashboard/semantic/dashboard-datasets/" + segment(datasetId) + "/linkmap",
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode validateDatasetHierarchyLink(String datasetId, String hierarchyId) {
        return validateDatasetHierarchyLink(datasetId, hierarchyId, defaultModule());
    }

    public JsonNode validateDatasetHierarchyLink(String datasetId, String hierarchyId, String moduleHeader) {
        return call("GET", "dashboard/semantic/dashboard-datasets/" + segment(datasetId) + "/validate/" + segment(hierarchyId),
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode linkHierarchyToDataset(String datasetId, Object body) {
        return linkHierarchyToDataset(datasetId, body, defaultModule());
    }

    public JsonNode linkHierarchyToDataset(String datasetId, Object body, String moduleHeader) {
        return call("POST", "dashboard/semantic/dashboard-datasets/" + segment(datasetId) + "/hierarchylinks",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode saveHierarchyLinkAliases(String id, Object body) {
        return saveHierarchyLinkAliases(id, body, defaultModule());
    }

    public JsonNode saveHierarchyLinkAliases(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/semantic/hierarchylinks/" + segment(id) + "/aliases",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode unlinkHierarchy(String id) {
        return unlinkHierarchy(id, defaultModule());
    }

    public JsonNode unlinkHierarchy(String id, String moduleHeader) {
        return call("DELETE", "dashboard/semantic/hierarchylinks/" + segment(id),
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode listDrillPaths(String dashboardId) {
        return listDrillPaths(dashboardId, defaultModule());
    }

    public JsonNode listDrillPaths(String dashboardId, String moduleHeader) {
        return call("GET", "dashboard/drillpaths",
                QueryString.create().add("dashboardId", dashboardId), null, moduleHeader);
    }

    public JsonNode createDrillPath(Object body) {
        return createDrillPath(body, defaultModule());
    }

    public JsonNode createDrillPath(Object body, String moduleHeader) {
        return call("POST", "dashboard/drillpaths", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateDrillPath(String id, Object body) {
        return updateDrillPath(id, body, defaultModule());
    }

    public JsonNode updateDrillPath(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/drillpaths/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteDrillPath(String id) {
        return deleteDrillPath(id, defaultModule());
    }

    public JsonNode deleteDrillPath(String id, String moduleHeader) {
        return call("DELETE", "dashboard/drillpaths/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode listMetrics(String moduleCode) {
        return listMetrics(moduleCode, defaultModule());
    }

    public JsonNode listMetrics(String moduleCode, String moduleHeader) {
        return call("GET", "dashboard/metrics", QueryString.create().add("moduleCode", moduleCode), null, moduleHeader);
    }

    public JsonNode getMetric(String id) {
        return getMetric(id, defaultModule());
    }

    public JsonNode getMetric(String id, String moduleHeader) {
        return call("GET", "dashboard/metrics/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode createMetric(Object body) {
        return createMetric(body, defaultModule());
    }

    public JsonNode createMetric(Object body, String moduleHeader) {
        return call("POST", "dashboard/metrics", QueryString.create(), wrap("metric", body), moduleHeader);
    }

    public JsonNode updateMetric(String id, Object body) {
        return updateMetric(id, body, defaultModule());
    }

    public JsonNode updateMetric(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/metrics/" + segment(id),
                QueryString.create(), wrap("metric", body), moduleHeader);
    }

    public JsonNode deleteMetric(String id) {
        return deleteMetric(id, defaultModule());
    }

    public JsonNode deleteMetric(String id, String moduleHeader) {
        return call("DELETE", "dashboard/metrics/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode getDashboard(String id, boolean editMode) {
        return getDashboard(id, editMode, defaultModule());
    }

    public JsonNode getDashboard(String id, boolean editMode, String moduleHeader) {
        return call("GET", "dashboard/" + segment(id),
                QueryString.create().add("editMode", editMode), null, moduleHeader);
    }

    public JsonNode createDashboard(Object body) {
        return createDashboard(body, defaultModule());
    }

    public JsonNode createDashboard(Object body, String moduleHeader) {
        return call("POST", "dashboard", QueryString.create(), body, moduleHeader);
    }

    public JsonNode updateDashboard(String id, Object body) {
        return updateDashboard(id, body, defaultModule());
    }

    public JsonNode updateDashboard(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/" + segment(id), QueryString.create(), body, moduleHeader);
    }

    public JsonNode deleteDashboard(String id) {
        return deleteDashboard(id, defaultModule());
    }

    public JsonNode deleteDashboard(String id, String moduleHeader) {
        return call("DELETE", "dashboard/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode cloneDashboard(Object body) {
        return cloneDashboard(body, defaultModule());
    }

    public JsonNode cloneDashboard(Object body, String moduleHeader) {
        return call("POST", "dashboard/child", QueryString.create(), body, moduleHeader);
    }

    public JsonNode saveDashboardLayout(String id, Object body) {
        return saveDashboardLayout(id, body, defaultModule());
    }

    public JsonNode saveDashboardLayout(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/" + segment(id) + "/layout", QueryString.create(), body, moduleHeader);
    }

    public JsonNode saveDashboard(String id, Object body) {
        return saveDashboard(id, body, defaultModule());
    }

    public JsonNode saveDashboard(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/" + segment(id) + "/save", QueryString.create(), body, moduleHeader);
    }

    public JsonNode shareDashboard(String id, Object body) {
        return shareDashboard(id, body, defaultModule());
    }

    public JsonNode shareDashboard(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/" + segment(id) + "/share", QueryString.create(), body, moduleHeader);
    }

    public JsonNode unshareDashboard(String id, Object body) {
        return unshareDashboard(id, body, defaultModule());
    }

    public JsonNode unshareDashboard(String id, Object body, String moduleHeader) {
        return call("DELETE", "dashboard/" + segment(id) + "/share", QueryString.create(), body, moduleHeader);
    }

    public JsonNode getDashboardPermissions(String id) {
        return getDashboardPermissions(id, defaultModule());
    }

    public JsonNode getDashboardPermissions(String id, String moduleHeader) {
        return call("GET", "dashboard/" + segment(id) + "/permissions", QueryString.create(), null, moduleHeader);
    }

    public JsonNode checkDashboardNameExists(String name, String excludeId) {
        return checkDashboardNameExists(name, excludeId, defaultModule());
    }

    public JsonNode checkDashboardNameExists(String name, String excludeId, String moduleHeader) {
        return call("GET", "dashboard/validator/name/" + segment(name),
                QueryString.create().add("excludeId", excludeId), null, moduleHeader);
    }

    public JsonNode getRequiredDatasets(Object body) {
        return getRequiredDatasets(body, defaultModule());
    }

    public JsonNode getRequiredDatasets(Object body, String moduleHeader) {
        return call("POST", "dashboard/required-datasets", QueryString.create(), body, moduleHeader);
    }

    public JsonNode publishDashboard(String id, Object body) {
        return publishDashboard(id, body, defaultModule());
    }

    public JsonNode publishDashboard(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/" + segment(id) + "/publish", QueryString.create(), body, moduleHeader);
    }

    public JsonNode rollbackDashboard(String id, Object body) {
        return rollbackDashboard(id, body, defaultModule());
    }

    public JsonNode rollbackDashboard(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/" + segment(id) + "/rollback", QueryString.create(), body, moduleHeader);
    }

    public JsonNode listDashboardVersions(String id) {
        return listDashboardVersions(id, defaultModule());
    }

    public JsonNode listDashboardVersions(String id, String moduleHeader) {
        return call("GET", "dashboard/" + segment(id) + "/versions", QueryString.create(), null, moduleHeader);
    }

    public JsonNode compareDashboardVersions(String id, int a, int b) {
        return compareDashboardVersions(id, a, b, defaultModule());
    }

    public JsonNode compareDashboardVersions(String id, int a, int b, String moduleHeader) {
        return call("GET", "dashboard/" + segment(id) + "/versions/compare",
                QueryString.create().add("a", a).add("b", b), null, moduleHeader);
    }

    public JsonNode getAssignedFilters(String id) {
        return getAssignedFilters(id, defaultModule());
    }

    public JsonNode getAssignedFilters(String id, String moduleHeader) {
        return call("GET", "dashboard/" + segment(id) + "/assigned-filters", QueryString.create(), null, moduleHeader);
    }

    public JsonNode saveAssignedFilters(String id, Object body) {
        return saveAssignedFilters(id, body, defaultModule());
    }

    public JsonNode saveAssignedFilters(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/" + segment(id) + "/assigned-filters", QueryString.create(), body, moduleHeader);
    }

    public JsonNode listChartTemplates() {
        return listChartTemplates(defaultModule());
    }

    public JsonNode listChartTemplates(String moduleHeader) {
        return call("GET", "dashboard/charttemplates", QueryString.create(), null, moduleHeader);
    }

    public JsonNode getWidgetDataBatch(Object body) {
        return getWidgetDataBatch(body, defaultModule());
    }

    public JsonNode getWidgetDataBatch(Object body, String moduleHeader) {
        return call("POST", "dashboard/widgets/data", QueryString.create(), body, moduleHeader);
    }

    public JsonNode addWidget(Object body) {
        return addWidget(body, defaultModule());
    }

    public JsonNode addWidget(Object body, String moduleHeader) {
        return call("POST", "dashboard/widgets", QueryString.create(), wrap("widget", body), moduleHeader);
    }

    public JsonNode updateWidget(String id, Object body) {
        return updateWidget(id, body, defaultModule());
    }

    public JsonNode updateWidget(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard/widgets/" + segment(id),
                QueryString.create(), wrap("widget", body), moduleHeader);
    }

    public JsonNode deleteWidget(String id) {
        return deleteWidget(id, defaultModule());
    }

    public JsonNode deleteWidget(String id, String moduleHeader) {
        return call("DELETE", "dashboard/widgets/" + segment(id), QueryString.create(), null, moduleHeader);
    }

    public JsonNode getWidgetData(String id, Object body) {
        return getWidgetData(id, body, defaultModule());
    }

    public JsonNode getWidgetData(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/widgets/" + segment(id) + "/data", QueryString.create(), body, moduleHeader);
    }

    public JsonNode drillDownWidget(String id, Object body) {
        return drillDownWidget(id, body, defaultModule());
    }

    public JsonNode drillDownWidget(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/widgets/" + segment(id) + "/drilldown",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode getWidgetDrillableFields(String id) {
        return getWidgetDrillableFields(id, defaultModule());
    }

    public JsonNode getWidgetDrillableFields(String id, String moduleHeader) {
        return call("GET", "dashboard/widgets/" + segment(id) + "/drillable-fields",
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode getWidgetHierarchyFieldMap(String id, String hierarchyId) {
        return getWidgetHierarchyFieldMap(id, hierarchyId, defaultModule());
    }

    public JsonNode getWidgetHierarchyFieldMap(String id, String hierarchyId, String moduleHeader) {
        return call("GET", "dashboard/widgets/" + segment(id) + "/hierarchies/" + segment(hierarchyId) + "/field-map",
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode crossDrillDownWidget(String id, Object body) {
        return crossDrillDownWidget(id, body, defaultModule());
    }

    public JsonNode crossDrillDownWidget(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/widgets/" + segment(id) + "/crossdrilldown",
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode createExport(String id, Object body) {
        return createExport(id, body, defaultModule());
    }

    public JsonNode createExport(String id, Object body, String moduleHeader) {
        return call("POST", "dashboard/" + segment(id) + "/exports", QueryString.create(), body, moduleHeader);
    }

    public JsonNode listMyExports() {
        return listMyExports(defaultModule());
    }

    public JsonNode listMyExports(String moduleHeader) {
        return call("GET", "dashboard/exports", QueryString.create(), null, moduleHeader);
    }

    public JsonNode getExport(String jobId) {
        return getExport(jobId, defaultModule());
    }

    public JsonNode getExport(String jobId, String moduleHeader) {
        return call("GET", "dashboard/exports/" + segment(jobId), QueryString.create(), null, moduleHeader);
    }

    public DashboardFile downloadExport(String jobId) {
        return downloadExport(jobId, defaultModule());
    }

    public DashboardFile downloadExport(String jobId, String moduleHeader) {
        return download("dashboard/exports/" + segment(jobId) + "/download", moduleHeader);
    }

    public JsonNode dismissExport(String jobId) {
        return dismissExport(jobId, defaultModule());
    }

    public JsonNode dismissExport(String jobId, String moduleHeader) {
        return call("DELETE", "dashboard/exports/" + segment(jobId), QueryString.create(), null, moduleHeader);
    }

    public JsonNode getPrincipalAccess(String principalType, String principalId) {
        return getPrincipalAccess(principalType, principalId, defaultModule());
    }

    public JsonNode getPrincipalAccess(String principalType, String principalId, String moduleHeader) {
        return call("GET", "dashboard-access/" + segment(principalType) + "/" + segment(principalId),
                QueryString.create(), null, moduleHeader);
    }

    public JsonNode savePrincipalAccess(String principalType, String principalId, Object body) {
        return savePrincipalAccess(principalType, principalId, body, defaultModule());
    }

    public JsonNode savePrincipalAccess(String principalType, String principalId, Object body, String moduleHeader) {
        return call("PUT", "dashboard-access/" + segment(principalType) + "/" + segment(principalId),
                QueryString.create(), body, moduleHeader);
    }

    public JsonNode getDatasetAccess(String id) {
        return getDatasetAccess(id, defaultModule());
    }

    public JsonNode getDatasetAccess(String id, String moduleHeader) {
        return call("GET", "dashboard-datasets/" + segment(id) + "/access", QueryString.create(), null, moduleHeader);
    }

    public JsonNode saveDatasetAccess(String id, Object body) {
        return saveDatasetAccess(id, body, defaultModule());
    }

    public JsonNode saveDatasetAccess(String id, Object body, String moduleHeader) {
        return call("PUT", "dashboard-datasets/" + segment(id) + "/access", QueryString.create(), body, moduleHeader);
    }

    public JsonNode listPublishedDashboards(String moduleCode, PageQuery page) {
        return listPublishedDashboards(moduleCode, page, defaultModule());
    }

    public JsonNode listPublishedDashboards(String moduleCode, PageQuery page, String moduleHeader) {
        return call("GET", "dashboard",
                QueryString.create().page(page).add("moduleCode", moduleCode), null, moduleHeader);
    }

    public JsonNode getInsightHub(String moduleCode, PageQuery page) {
        return getInsightHub(moduleCode, page, moduleOr(moduleCode));
    }

    public JsonNode getInsightHub(String moduleCode, PageQuery page, String moduleHeader) {
        return call("GET", "dashboard/hub",
                QueryString.create().page(page).add("moduleCode", moduleCode), null, moduleHeader);
    }

    public JsonNode listAllDashboards(PageQuery page) {
        return listAllDashboards(page, defaultModule());
    }

    public JsonNode listAllDashboards(PageQuery page, String moduleHeader) {
        return call("GET", "dashboard/all", QueryString.create().page(page), null, moduleHeader);
    }

    public JsonNode listActiveDashboards() {
        return listActiveDashboards(defaultModule());
    }

    public JsonNode listActiveDashboards(String moduleHeader) {
        return call("GET", "dashboard/active", QueryString.create(), null, moduleHeader);
    }

    public JsonNode getDashboardsByIds(List<String> ids) {
        return getDashboardsByIds(ids, defaultModule());
    }

    public JsonNode getDashboardsByIds(List<String> ids, String moduleHeader) {
        return call("GET", "dashboard/ids", QueryString.create().addAll("id", ids), null, moduleHeader);
    }
}
