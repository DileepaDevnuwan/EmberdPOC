# API reference: 107 endpoints

Every OSOS Dashboard service endpoint, with the Java and PHP library method that calls it.

- **Option B (proxy):** the product route `/osos-dashboard/api/v1/embed/**` forwards every endpoint below; no code per endpoint.
- **Option A (own endpoints):** the product endpoint calls the method in the Java or PHP column. The method sends the call as the signed-in user.
- **Endpoint** paths are relative to `/api/v1/embed` on the service, and to `/osos-dashboard/api/v1/embed` on the product proxy.
- **Capability** is what the user token needs; `TenantAdmin` passes every check.
- **Used by** names the OSOS screen, or the product page, that makes the call. "Not used by a screen" = available for a product's own feature or script.
- Every method except the first five also takes the module code: a trailing `String moduleHeader` overload in Java, the trailing `?string $moduleCode` in PHP (sent as `X-Dashboard-Module`).
- Java methods return Jackson `JsonNode` (`downloadExport` returns `DashboardFile`, `requestToken` returns `DashboardToken`); PHP methods return `DashboardResponse` (`status`, `data`). Errors: Java throws `OsosDashboardException` with the service status and body; PHP returns them in `DashboardResponse` (`ok()` is false) and throws `TransportException` when the service cannot be reached.
- Request and response fields, enums and examples for each endpoint: `catalog/ENDPOINTS.md` in the library folder.

## Session and configuration (3)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `POST /token` | `requestToken()` | `requestToken(array $parameters = [])` | none (anonymous, client id/secret) | Library (server side) |
| `GET /config` | `getConfig()` | `getConfig()` | Viewer | Elements (start-up) |
| `GET /me/capabilities` | `getMyCapabilities()` | `getMyCapabilities()` | Viewer | Your menu, osos-access |

## Modules (2)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /modules` | `listModules()` | `listModules()` | Viewer | Product page (module picker) |
| `PUT /modules` | `seedModules(Object body)` | `seedModules(array $modules)` | TenantAdmin | Setup (step 0) |

## Data connections (18)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /data-sources/types` | `listDataSourceTypes()` | `listDataSourceTypes(?string $moduleCode = null)` | DatasetAdmin | osos-data-sources |
| `GET /data-sources` | `listDataSources()` | `listDataSources(?string $moduleCode = null)` | DatasetAdmin | osos-data-sources page |
| `GET /data-sources/{id}` | `getDataSource(String id)` | `getDataSource(string $id, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources |
| `POST /data-sources` | `createDataSource(Object body)` | `createDataSource(array $dataSource, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources |
| `PUT /data-sources/{id}` | `updateDataSource(String id, Object body)` | `updateDataSource(string $id, array $dataSource, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources |
| `DELETE /data-sources/{id}` | `deleteDataSource(String id)` | `deleteDataSource(string $id, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources page |
| `POST /data-sources/test` | `testDataSourceSettings(Object body)` | `testDataSourceSettings(array $dataSource, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources |
| `POST /data-sources/{id}/test` | `testDataSource(String id)` | `testDataSource(string $id, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources page |
| `GET /data-sources/{id}/objects` | `listDataSourceObjects(String id)` | `listDataSourceObjects(string $id, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources, osos-dataset-form |
| `GET /data-sources/{id}/columns` | `listDataSourceColumns(String id, String name, String schema)` | `listDataSourceColumns(string $id, string $name, ?string $schema = null, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources, osos-dataset-form |
| `GET /data-sources/{id}/relationships` | `listDataSourceRelationships(String id)` | `listDataSourceRelationships(string $id, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources, osos-dataset-form |
| `POST /data-sources/{id}/preview` | `previewDataSourceObject(String id, Object body)` | `previewDataSourceObject(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources, osos-dataset-form |
| `GET /data-sources/{id}/permissions` | `getDataSourcePermissions(String id)` | `getDataSourcePermissions(string $id, ?string $moduleCode = null)` | DatasetAdmin | osos-data-sources |
| `PUT /data-sources/{id}/permissions` | `saveDataSourcePermissions(String id, Object body)` | `saveDataSourcePermissions(string $id, array $permissions, ?string $moduleCode = null)` | ConnectionAdmin | osos-data-sources |
| `POST /data-source-queries/{id}/design/render` | `renderQueryDesign(String id, Object body)` | `renderQueryDesign(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form (query designer) |
| `POST /data-source-queries/{id}/design/validate-formula` | `validateQueryFormula(String id, Object body)` | `validateQueryFormula(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form (query designer) |
| `POST /data-source-queries/{id}/preview` | `previewDataSourceQuery(String id, Object body)` | `previewDataSourceQuery(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form (query designer) |
| `POST /data-source-queries/{id}/describe` | `describeDataSourceQuery(String id, Object body)` | `describeDataSourceQuery(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form (query designer) |

## Datasets (15)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard-datasets` | `listDatasets(PageQuery page)` | `listDatasets(int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | Viewer | Product page, builder, Access page |
| `GET /dashboard-datasets/{id}` | `getDataset(String id)` | `getDataset(string $id, ?string $moduleCode = null)` | Viewer | osos-dataset-form, builder, Access page |
| `POST /dashboard-datasets` | `createDataset(Object body)` | `createDataset(array $dataset, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `PUT /dashboard-datasets/{id}` | `updateDataset(String id, Object body)` | `updateDataset(string $id, array $dataset, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `DELETE /dashboard-datasets/{id}` | `deleteDataset(String id)` | `deleteDataset(string $id, ?string $moduleCode = null)` | DatasetAdmin | Product page |
| `GET /dashboard-datasets/{id}/detect-fields` | `detectDatasetFields(String id)` | `detectDatasetFields(string $id, ?string $moduleCode = null)` | Viewer | osos-dataset-form |
| `POST /dashboard-datasets/{id}/fields` | `addDatasetField(String id, Object body)` | `addDatasetField(string $id, array $field, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `PUT /dashboard-datasets/fields/{fieldId}` | `updateDatasetField(String fieldId, Object body)` | `updateDatasetField(string $fieldId, array $field, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `DELETE /dashboard-datasets/fields/{fieldId}` | `deleteDatasetField(String fieldId)` | `deleteDatasetField(string $fieldId, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `PUT /dashboard-datasets/{id}/parameters` | `saveDatasetParameters(String id, Object body)` | `saveDatasetParameters(string $id, array $parameters, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `GET /dashboard-datasets/{id}/dropdown-values` | `getDatasetDropdownValues(String id, String valueField, String labelField)` | `getDatasetDropdownValues(string $id, array $query = [], ?string $moduleCode = null)` | Viewer | builder, viewer |
| `GET /dashboard-datasets/{id}/dropdown-options` | `getDatasetDropdownOptions(String id, DropdownQuery options)` | `getDatasetDropdownOptions(string $id, array $query = [], ?string $moduleCode = null)` | Viewer | osos-dataset-form, osos-filter-form |
| `POST /dashboard-datasets/save` | `saveNewDataset(Object body)` | `saveNewDataset(array $dataset, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form |
| `PUT /dashboard-datasets/save` | `saveExistingDataset(Object body)` | `saveExistingDataset(array $dataset, ?string $moduleCode = null)` | DatasetAdmin | osos-dataset-form |
| `POST /dashboard-datasets/{id}/preview-as` | `previewDatasetAs(String id, Object body)` | `previewDatasetAs(string $id, array $request, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |

## Filters (7)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard-filters` | `listFilters(String moduleScope, PageQuery page)` | `listFilters(?string $moduleScope = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | Viewer | Product page, builder |
| `GET /dashboard-filters/{id}` | `getFilter(String id)` | `getFilter(string $id, ?string $moduleCode = null)` | Viewer | osos-filter-form |
| `POST /dashboard-filters` | `createFilter(Object body)` | `createFilter(array $filter, ?string $moduleCode = null)` | Builder | osos-filter-form |
| `PUT /dashboard-filters/{id}` | `updateFilter(String id, Object body)` | `updateFilter(string $id, array $filter, ?string $moduleCode = null)` | Builder | osos-filter-form |
| `DELETE /dashboard-filters/{id}` | `deleteFilter(String id)` | `deleteFilter(string $id, ?string $moduleCode = null)` | Builder | Product page |
| `GET /dashboard-filters/{id}/dropdown-values` | `getFilterDropdownValues(String id)` | `getFilterDropdownValues(string $id, ?string $moduleCode = null)` | Viewer | viewer (filter bar) |
| `GET /dashboard-filters/{id}/dropdown-options` | `getFilterDropdownOptions(String id, DropdownQuery options)` | `getFilterDropdownOptions(string $id, array $query = [], ?string $moduleCode = null)` | Viewer | viewer (filter bar) |

## Hierarchies (11)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard/semantic/hierarchies` | `listHierarchies(String module, PageQuery page)` | `listHierarchies(?string $module = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | Viewer | Product page |
| `GET /dashboard/semantic/hierarchies/active` | `listActiveHierarchies(String module)` | `listActiveHierarchies(array $query = [], ?string $moduleCode = null)` | Viewer | builder, viewer (hierarchy drill) |
| `GET /dashboard/semantic/hierarchies/{id}` | `getHierarchy(String id)` | `getHierarchy(string $id, ?string $moduleCode = null)` | Viewer | osos-hierarchy-form |
| `POST /dashboard/semantic/hierarchies` | `createHierarchy(Object body)` | `createHierarchy(array $hierarchy, ?string $moduleCode = null)` | DatasetAdmin | osos-hierarchy-form |
| `PUT /dashboard/semantic/hierarchies/{id}` | `updateHierarchy(String id, Object body)` | `updateHierarchy(string $id, array $hierarchy, ?string $moduleCode = null)` | DatasetAdmin | osos-hierarchy-form |
| `DELETE /dashboard/semantic/hierarchies/{id}` | `deleteHierarchy(String id)` | `deleteHierarchy(string $id, ?string $moduleCode = null)` | DatasetAdmin | Product page |
| `GET /dashboard/semantic/dashboard-datasets/{datasetId}/linkmap` | `getDatasetHierarchyLinkMap(String datasetId)` | `getDatasetHierarchyLinkMap(string $datasetId, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | `validateDatasetHierarchyLink(String datasetId, String hierarchyId)` | `validateDatasetHierarchyLink(string $datasetId, string $hierarchyId, ?string $moduleCode = null)` | Viewer | osos-hierarchy-form |
| `POST /dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks` | `linkHierarchyToDataset(String datasetId, Object body)` | `linkHierarchyToDataset(string $datasetId, array $link, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `PUT /dashboard/semantic/hierarchylinks/{id}/aliases` | `saveHierarchyLinkAliases(String id, Object body)` | `saveHierarchyLinkAliases(string $id, array $aliases, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `DELETE /dashboard/semantic/hierarchylinks/{id}` | `unlinkHierarchy(String id)` | `unlinkHierarchy(string $id, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |

## Drill paths (4)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard/drillpaths` | `listDrillPaths(String dashboardId)` | `listDrillPaths(string $dashboardId, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `POST /dashboard/drillpaths` | `createDrillPath(Object body)` | `createDrillPath(array $drillPath, ?string $moduleCode = null)` | Builder | not used by a screen |
| `PUT /dashboard/drillpaths/{id}` | `updateDrillPath(String id, Object body)` | `updateDrillPath(string $id, array $drillPath, ?string $moduleCode = null)` | Builder | not used by a screen |
| `DELETE /dashboard/drillpaths/{id}` | `deleteDrillPath(String id)` | `deleteDrillPath(string $id, ?string $moduleCode = null)` | Builder | not used by a screen |

## Metrics (5)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard/metrics` | `listMetrics(String moduleCode)` | `listMetrics(array $query = [], ?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/metrics/{id}` | `getMetric(String id)` | `getMetric(string $id, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `POST /dashboard/metrics` | `createMetric(Object body)` | `createMetric(array $metric, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `PUT /dashboard/metrics/{id}` | `updateMetric(String id, Object body)` | `updateMetric(string $id, array $metric, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |
| `DELETE /dashboard/metrics/{id}` | `deleteMetric(String id)` | `deleteMetric(string $id, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |

## Dashboards (18)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard/{id}` | `getDashboard(String id, boolean editMode)` | `getDashboard(string $id, bool $editMode = false, ?string $moduleCode = null)` | Viewer | builder, viewer |
| `POST /dashboard` | `createDashboard(Object body)` | `createDashboard(array $dashboard, ?string $moduleCode = null)` | Builder | osos-create-dashboard |
| `PUT /dashboard/{id}` | `updateDashboard(String id, Object body)` | `updateDashboard(string $id, array $dashboard, ?string $moduleCode = null)` | Builder | builder |
| `DELETE /dashboard/{id}` | `deleteDashboard(String id)` | `deleteDashboard(string $id, ?string $moduleCode = null)` | Builder | Product page |
| `POST /dashboard/child` | `cloneDashboard(Object body)` | `cloneDashboard(array $request, ?string $moduleCode = null)` | Builder | osos-create-dashboard, builder |
| `PUT /dashboard/{id}/layout` | `saveDashboardLayout(String id, Object body)` | `saveDashboardLayout(string $id, array $layout, ?string $moduleCode = null)` | Builder | builder |
| `PUT /dashboard/{id}/save` | `saveDashboard(String id, Object body)` | `saveDashboard(string $id, array $dashboard, ?string $moduleCode = null)` | Builder | not used by a screen |
| `POST /dashboard/{id}/share` | `shareDashboard(String id, Object body)` | `shareDashboard(string $id, array $shares, ?string $moduleCode = null)` | Builder | not used by a screen |
| `DELETE /dashboard/{id}/share` | `unshareDashboard(String id, Object body)` | `unshareDashboard(string $id, array $principal, ?string $moduleCode = null)` | Builder | not used by a screen |
| `GET /dashboard/{id}/permissions` | `getDashboardPermissions(String id)` | `getDashboardPermissions(string $id, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/validator/name/{name}` | `checkDashboardNameExists(String name, String excludeId)` | `checkDashboardNameExists(string $name, array $query = [], ?string $moduleCode = null)` | Viewer | osos-create-dashboard |
| `POST /dashboard/required-datasets` | `getRequiredDatasets(Object body)` | `getRequiredDatasets(array $request, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `POST /dashboard/{id}/publish` | `publishDashboard(String id, Object body)` | `publishDashboard(string $id, array\\|string $publish, ?string $moduleCode = null)` | Builder | builder (Publish) |
| `POST /dashboard/{id}/rollback` | `rollbackDashboard(String id, Object body)` | `rollbackDashboard(string $id, array\\|int $rollback, ?string $moduleCode = null)` | Builder | not used by a screen |
| `GET /dashboard/{id}/versions` | `listDashboardVersions(String id)` | `listDashboardVersions(string $id, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/{id}/versions/compare` | `compareDashboardVersions(String id, int a, int b)` | `compareDashboardVersions(string $id, int $a, int $b, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/{id}/assigned-filters` | `getAssignedFilters(String id)` | `getAssignedFilters(string $id, ?string $moduleCode = null)` | Viewer | builder |
| `PUT /dashboard/{id}/assigned-filters` | `saveAssignedFilters(String id, Object body)` | `saveAssignedFilters(string $id, array $filters, ?string $moduleCode = null)` | Builder | builder |

## Widgets (10)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard/charttemplates` | `listChartTemplates()` | `listChartTemplates(?string $moduleCode = null)` | Viewer | builder (widget library) |
| `POST /dashboard/widgets/data` | `getWidgetDataBatch(Object body)` | `getWidgetDataBatch(array $items, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `POST /dashboard/widgets` | `addWidget(Object body)` | `addWidget(array $widget, ?string $moduleCode = null)` | Builder | builder |
| `PUT /dashboard/widgets/{id}` | `updateWidget(String id, Object body)` | `updateWidget(string $id, array $widget, ?string $moduleCode = null)` | Builder | builder |
| `DELETE /dashboard/widgets/{id}` | `deleteWidget(String id)` | `deleteWidget(string $id, ?string $moduleCode = null)` | Builder | builder |
| `POST /dashboard/widgets/{id}/data` | `getWidgetData(String id, Object body)` | `getWidgetData(string $id, ?array $request = null, ?string $moduleCode = null)` | Viewer | viewer, builder |
| `POST /dashboard/widgets/{id}/drilldown` | `drillDownWidget(String id, Object body)` | `drillDownWidget(string $id, array $request, ?string $moduleCode = null)` | Viewer | viewer |
| `GET /dashboard/widgets/{id}/drillable-fields` | `getWidgetDrillableFields(String id)` | `getWidgetDrillableFields(string $id, ?string $moduleCode = null)` | Viewer | viewer |
| `GET /dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | `getWidgetHierarchyFieldMap(String id, String hierarchyId)` | `getWidgetHierarchyFieldMap(string $id, string $hierarchyId, ?string $moduleCode = null)` | Viewer | builder, viewer (hierarchy drill) |
| `POST /dashboard/widgets/{id}/crossdrilldown` | `crossDrillDownWidget(String id, Object body)` | `crossDrillDownWidget(string $id, array $request, ?string $moduleCode = null)` | Viewer | viewer |

## Export (5)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `POST /dashboard/{id}/exports` | `createExport(String id, Object body)` | `createExport(string $id, array $request = [], ?string $moduleCode = null)` | Viewer | viewer (Export) |
| `GET /dashboard/exports` | `listMyExports()` | `listMyExports(?string $moduleCode = null)` | Viewer | viewer (export tray) |
| `GET /dashboard/exports/{jobId}` | `getExport(String jobId)` | `getExport(string $jobId, ?string $moduleCode = null)` | Viewer | viewer (export tray) |
| `GET /dashboard/exports/{jobId}/download` | `downloadExport(String jobId)` | `downloadExport(string $jobId, ?string $moduleCode = null): DashboardFile` | Viewer | viewer (export tray) |
| `DELETE /dashboard/exports/{jobId}` | `dismissExport(String jobId)` | `dismissExport(string $jobId, ?string $moduleCode = null)` | Viewer | viewer (export tray) |

## Access (4)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard-access/{principalType}/{principalId}` | `getPrincipalAccess(String principalType, String principalId)` | `getPrincipalAccess(Osos\DashboardHost\Enums\PrincipalType\\|string $principalType, string $principalId, ?string $moduleCode = null)` | DatasetAdmin | osos-access |
| `PUT /dashboard-access/{principalType}/{principalId}` | `savePrincipalAccess(String principalType, String principalId, Object body)` | `savePrincipalAccess(Osos\DashboardHost\Enums\PrincipalType\\|string $principalType, string $principalId, array $access, ?string $moduleCode = null)` | DatasetAdmin | osos-access |
| `GET /dashboard-datasets/{id}/access` | `getDatasetAccess(String id)` | `getDatasetAccess(string $id, ?string $moduleCode = null)` | Viewer | not used by a screen |
| `PUT /dashboard-datasets/{id}/access` | `saveDatasetAccess(String id, Object body)` | `saveDatasetAccess(string $id, array $grants, ?string $moduleCode = null)` | DatasetAdmin | not used by a screen |

## Insight Hub and lists (5)

| Endpoint | Java method | PHP method | Capability | Used by |
| --- | --- | --- | --- | --- |
| `GET /dashboard` | `listPublishedDashboards(String moduleCode, PageQuery page)` | `listPublishedDashboards(?string $moduleCode = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [])` | Viewer | Product page (optional) |
| `GET /dashboard/hub` | `getInsightHub(String moduleCode, PageQuery page)` | `getInsightHub(string $moduleCode, array $query = [])` | Viewer | Product page |
| `GET /dashboard/all` | `listAllDashboards(PageQuery page)` | `listAllDashboards(array $query = [], ?string $moduleCode = null)` | Viewer | Product page, Access page |
| `GET /dashboard/active` | `listActiveDashboards()` | `listActiveDashboards(?string $moduleCode = null)` | Viewer | not used by a screen |
| `GET /dashboard/ids` | `getDashboardsByIds(List<String> ids)` | `getDashboardsByIds(array $ids, ?string $moduleCode = null)` | Viewer | not used by a screen |
