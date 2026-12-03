# OSOS Dashboard: Java calls page by page

For: the Java (Spring Boot) product team.

This file lists, for every Dashboard page, each `OsosDashboardClient` call your back end makes, such as `client.createDashboard(...)`. All 107 methods of `om.osos:osos-dashboard-host:1.2.0` are covered.

- Use this when you write your own endpoints (Option A). With the proxy (Option B) the same calls happen without code; see `OPTION-B-GUIDE.md`.
- `client` is the injected `OsosDashboardClient`. Each call runs as the user returned by your `OsosDashboardUserProvider` (id, roles, capabilities, tenant).
- Every method returns Jackson `JsonNode`, except `downloadExport` (`DashboardFile`) and `requestToken` (`DashboardToken`). New ids come back as text: `.asText()`.
- Module: call `client.withModule("SALES")` once, or pass a trailing `String moduleHeader` (every method except Config/Session and Modules has that overload).
- Errors: the client throws `OsosDashboardException` with Dashboard's status and body. The library's exception handler returns them to the browser unchanged.
- Paging: `PageQuery.of(top, skip)`, optionally `.withFilter("contains(tolower(name),'sales')")` and `.withOrderBy("Name")`. Lists return `{ count, items }`.

```java
@RestController
@RequestMapping("/api/dashboard")
public class DashboardPagesController {

    private final OsosDashboardClient client;

    public DashboardPagesController(OsosDashboardClient client) {
        this.client = client.withModule("SALES");
    }

    @GetMapping("/hub")
    public JsonNode hub(@RequestParam(defaultValue = "0") int skip) {
        return client.getInsightHub("SALES", PageQuery.of(20, skip));
    }

    @PostMapping
    public String create(@RequestBody DashboardRequest request) {
        return client.createDashboard(request).asText();
    }
}
```

Pages in this file:

| # | Page | Who |
| --- | --- | --- |
| 0 | Every page (start-up, menu) | everyone |
| 1 | Insight Hub | Viewer |
| 2 | Dashboard list | Builder |
| 3 | Create dashboard dialog | Builder |
| 4 | Dashboard builder (edit) | Builder |
| 5 | Dashboard viewer (view, drill, filters) | Viewer |
| 6 | Export | Viewer + Export bit |
| 7 | Dataset list | DatasetAdmin |
| 8 | Dataset form (create, edit, view) | DatasetAdmin |
| 9 | Data connections | DatasetAdmin to read, ConnectionAdmin to change |
| 10 | Filters (list and form) | Builder |
| 11 | Hierarchies (list and form) | DatasetAdmin |
| 12 | Dashboard access (role and user) | DatasetAdmin / TenantAdmin |
| 13 | Metrics (optional page) | DatasetAdmin |
| 14 | Drill paths (optional, inside the builder) | Builder |
| 15 | Versions (optional page) | Builder |
| 16 | Setup, scripts and other lists | TenantAdmin / your code |

---

## 0. Every page (start-up, menu)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Load licence features and limits | `client.getConfig()` | `GET /config` |
| Show or hide menu items for the user | `client.getMyCapabilities()` | `GET /me/capabilities` |
| Module picker | `client.listModules()` | `GET /modules` |
| Token (done by the library, never call it yourself for the browser) | `client.requestToken()` | `POST /token` |

```java
JsonNode me = client.getMyCapabilities();          // { userId, roles[], capabilities[] }
boolean canBuild = hasCapability(me, "Builder") || hasCapability(me, "TenantAdmin");
```

## 1. Insight Hub

| UI action | Java call | HTTP |
| --- | --- | --- |
| Show published dashboards of `GLOBAL` + the module (cards, search, paging) | `client.getInsightHub("SALES", PageQuery.of(20, skip).withFilter(filter))` | `GET /dashboard/hub?moduleCode=SALES` |
| Click a card | open page 5 (viewer) with the id | |

`getInsightHub` sends `moduleCode` as the `X-Dashboard-Module` header too.

## 2. Dashboard list (designers)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Rows, search, paging (drafts included) | `client.listAllDashboards(PageQuery.of(20, skip).withOrderBy("Name"))` | `GET /dashboard/all` |
| New | open page 3 | |
| Edit | open page 4 with the id | |
| View | open page 5 with the id | |
| Delete | `client.deleteDashboard(id)` | `DELETE /dashboard/{id}` |

Each row has `canEdit`, `canDelete`, `canClone`, `isOwner` and `publishState` (0 draft, 1 published): use them to enable buttons.

## 3. Create dashboard dialog

| UI action | Java call | HTTP |
| --- | --- | --- |
| Module dropdown | `client.listModules()` | `GET /modules` |
| "Clone from" dropdown | `client.listAllDashboards(PageQuery.of(50, 0))` | `GET /dashboard/all` |
| Name already used? (while typing) | `client.checkDashboardNameExists(name, null)` | `GET /dashboard/validator/name/{name}` |
| Create | `client.createDashboard(DashboardRequest.of("SALES_OVERVIEW", "Sales overview", "SALES")).asText()` | `POST /dashboard` |
| Create as a copy | `client.cloneDashboard(Map.of("parentDashboardId", sourceId, "name", "Sales overview (copy)", "code", "SALES_OVERVIEW_2"))` | `POST /dashboard/child` |

The new dashboard is a draft. Open it in the builder (page 4).

## 4. Dashboard builder (edit)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Open in edit mode | `client.getDashboard(id, true)` | `GET /dashboard/{id}?editMode=true` |
| Widget library (chart types) | `client.listChartTemplates()` | `GET /dashboard/charttemplates` |
| Dataset picker | `client.listDatasets(PageQuery.of(50, 0))` | `GET /dashboard-datasets` |
| Fields of the chosen dataset | `client.getDataset(datasetId)` | `GET /dashboard-datasets/{id}` |
| Field value list in a widget setting | `client.getDatasetDropdownValues(datasetId, "Region", "Region")` | `GET /dashboard-datasets/{id}/dropdown-values` |
| Change name, description, module | `client.updateDashboard(id, DashboardRequest.of("SALES_OVERVIEW", "Sales overview 2026", "SALES"))` | `PUT /dashboard/{id}` |
| Add a widget | `client.addWidget(WidgetRequest.raw(id, "Sales by region", "BAR", datasetId, WidgetConfig.of("Region", "Amount", "SUM"))).asText()` | `POST /dashboard/widgets` |
| Add a metric widget | `client.addWidget(WidgetRequest.metric(id, "Revenue", "KPI", metricId, "Region"))` | `POST /dashboard/widgets` |
| Change a widget | `client.updateWidget(widgetId, WidgetRequest.raw(id, "Sales by region", "PIE", datasetId, config))` | `PUT /dashboard/widgets/{id}` |
| Remove a widget | `client.deleteWidget(widgetId)` | `DELETE /dashboard/widgets/{id}` |
| Preview a widget's data | `client.getWidgetData(widgetId, WidgetDataRequest.all())` | `POST /dashboard/widgets/{id}/data` |
| Move / resize widgets | `client.saveDashboardLayout(id, Map.of("dashboardId", id, "layoutData", layoutJson))` | `PUT /dashboard/{id}/layout` |
| Save header, widgets and layout in one call | `client.saveDashboard(id, saveBody)` | `PUT /dashboard/{id}/save` |
| Filter bar: filters to choose from | `client.listFilters(null, PageQuery.of(50, 0))` | `GET /dashboard-filters` |
| Filter bar: current filters | `client.getAssignedFilters(id)` | `GET /dashboard/{id}/assigned-filters` |
| Filter bar: save | `client.saveAssignedFilters(id, List.of(Map.of("filterDefinitionId", filterId, "displayOrder", 1)))` | `PUT /dashboard/{id}/assigned-filters` |
| Publish | `client.publishDashboard(id, PublishRequest.of("First release"))` | `POST /dashboard/{id}/publish` |
| Clone from the builder | `client.cloneDashboard(cloneBody)` | `POST /dashboard/child` |

Drill paths for the builder: page 14. Versions: page 15.

## 5. Dashboard viewer (view, drill, filters)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Open (published version) | `client.getDashboard(id, false)` | `GET /dashboard/{id}?editMode=false` |
| Data of one widget | `client.getWidgetData(widgetId, WidgetDataRequest.all())` | `POST /dashboard/widgets/{id}/data` |
| Data with the filter bar values | `client.getWidgetData(widgetId, WidgetDataRequest.filtered(List.of(new WidgetFilter("Region", "=", "North"))))` | `POST /dashboard/widgets/{id}/data` |
| Data of many widgets in one call | `client.getWidgetDataBatch(List.of(Map.of("widgetId", w1), Map.of("widgetId", w2)))` | `POST /dashboard/widgets/data` |
| Filter bar of the dashboard | `client.getAssignedFilters(id)` | `GET /dashboard/{id}/assigned-filters` |
| Filter dropdown values (paged) | `client.getFilterDropdownOptions(filterId, DropdownQuery.page(0, 50))` | `GET /dashboard-filters/{id}/dropdown-options` |
| Filter dropdown values (all) | `client.getFilterDropdownValues(filterId)` | `GET /dashboard-filters/{id}/dropdown-values` |
| Which fields can be drilled | `client.getWidgetDrillableFields(widgetId)` | `GET /dashboard/widgets/{id}/drillable-fields` |
| Drill down on a bar / slice | `client.drillDownWidget(widgetId, Map.of("clickedValue", "North", "drillStack", List.of()))` | `POST /dashboard/widgets/{id}/drilldown` |
| Hierarchies for drill | `client.listActiveHierarchies("SALES")` | `GET /dashboard/semantic/hierarchies/active` |
| Widget fields mapped to a hierarchy | `client.getWidgetHierarchyFieldMap(widgetId, hierarchyId)` | `GET /dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` |
| Cross drill (another hierarchy level) | `client.crossDrillDownWidget(widgetId, crossDrillBody)` | `POST /dashboard/widgets/{id}/crossdrilldown` |

## 6. Export (from the viewer)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Export the whole dashboard | `client.createExport(id, ExportRequest.fullDashboard(DashboardExportFormat.Pdf))` | `POST /dashboard/{id}/exports` (202) |
| Export chosen widgets | `client.createExport(id, ExportRequest.widgets(DashboardExportFormat.Excel, List.of(w1, w2)))` | `POST /dashboard/{id}/exports` |
| Progress of one job | `client.getExport(jobId)` | `GET /dashboard/exports/{jobId}` |
| Export tray (my jobs) | `client.listMyExports()` | `GET /dashboard/exports` |
| Download the file | `client.downloadExport(jobId)` → `DashboardFile` | `GET /dashboard/exports/{jobId}/download` |
| Remove a finished job from the tray | `client.dismissExport(jobId)` | `DELETE /dashboard/exports/{jobId}` |

Formats: `Excel`, `Pdf`, `Png`. Poll `getExport` until `status` is `2` (completed) or `3`-`6` (failed, expired...). Files are kept 24 hours.

```java
@GetMapping("/exports/{jobId}/download")
public ResponseEntity<byte[]> download(@PathVariable String jobId) {
    DashboardFile file = client.downloadExport(jobId);
    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .body(file.content());
}
```

## 7. Dataset list

| UI action | Java call | HTTP |
| --- | --- | --- |
| Rows, search, paging | `client.listDatasets(PageQuery.of(20, skip))` | `GET /dashboard-datasets` |
| New / Edit / View | open page 8 | |
| Delete | `client.deleteDataset(id)` | `DELETE /dashboard-datasets/{id}` |

## 8. Dataset form (create, edit, view)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Open for edit or view | `client.getDataset(id)` | `GET /dashboard-datasets/{id}` |
| Data connection dropdown | `client.listDataSources()` | `GET /data-sources` |
| Tables and views of the connection | `client.listDataSourceObjects(dataSourceId)` | `GET /data-sources/{id}/objects` |
| Columns of a table | `client.listDataSourceColumns(dataSourceId, "orders", "public")` | `GET /data-sources/{id}/columns` |
| Joins for the query designer | `client.listDataSourceRelationships(dataSourceId)` | `GET /data-sources/{id}/relationships` |
| First rows of a table | `client.previewDataSourceObject(dataSourceId, Map.of("schema", "public", "name", "orders"))` | `POST /data-sources/{id}/preview` |
| Query designer → SQL | `client.renderQueryDesign(dataSourceId, Map.of("design", design))` | `POST /data-source-queries/{id}/design/render` |
| Check a formula column | `client.validateQueryFormula(dataSourceId, formulaBody)` | `POST /data-source-queries/{id}/design/validate-formula` |
| Run the query (first 100 rows) | `client.previewDataSourceQuery(dataSourceId, Map.of("sqlQuery", sql))` | `POST /data-source-queries/{id}/preview` |
| Result columns of the query | `client.describeDataSourceQuery(dataSourceId, Map.of("sqlQuery", sql))` | `POST /data-source-queries/{id}/describe` |
| Detect fields of a saved dataset | `client.detectDatasetFields(id)` | `GET /dashboard-datasets/{id}/detect-fields` |
| Save new (source + fields in one call) | `client.saveNewDataset(DatasetRequest.directSql("SALES_ORDERS", "Sales orders", dataSourceId, sql, List.of(DatasetField.dimension("Region", "Region", FieldDataType.String), DatasetField.metric("Amount", "Amount", FieldDataType.Number)))).asText()` | `POST /dashboard-datasets/save` |
| Save changes | `client.saveExistingDataset(request.withId(id))` | `PUT /dashboard-datasets/save` |
| Field values (paged) | `client.getDatasetDropdownOptions(id, DropdownQuery.fields("Region", "Region"))` | `GET /dashboard-datasets/{id}/dropdown-options` |
| Query parameters | `client.saveDatasetParameters(id, List.of(Map.of("parameterName", "fromDate", "displayName", "From date", "defaultValue", "2026-01-01", "isRequired", false)))` | `PUT /dashboard-datasets/{id}/parameters` |
| See rows as another user (row rule check) | `client.previewDatasetAs(id, Map.of("principal", Map.of("roles", List.of("Sales"))))` | `POST /dashboard-datasets/{id}/preview-as` |

Other ways to write a dataset (scripts, one field at a time):

| Action | Java call | HTTP |
| --- | --- | --- |
| Create only the header | `client.createDataset(body)` | `POST /dashboard-datasets` |
| Update only the header | `client.updateDataset(id, body)` | `PUT /dashboard-datasets/{id}` |
| Add a field | `client.addDatasetField(id, fieldBody)` | `POST /dashboard-datasets/{id}/fields` |
| Change a field | `client.updateDatasetField(fieldId, fieldBody)` | `PUT /dashboard-datasets/fields/{fieldId}` |
| Remove a field | `client.deleteDatasetField(fieldId)` | `DELETE /dashboard-datasets/fields/{fieldId}` |

Hierarchy links of the dataset (a "Hierarchies" tab on the form):

| UI action | Java call | HTTP |
| --- | --- | --- |
| Linked hierarchies and their columns | `client.getDatasetHierarchyLinkMap(id)` | `GET /dashboard/semantic/dashboard-datasets/{id}/linkmap` |
| Can this hierarchy be linked? | `client.validateDatasetHierarchyLink(id, hierarchyId)` | `GET …/dashboard-datasets/{id}/validate/{hierarchyId}` |
| Link | `client.linkHierarchyToDataset(id, Map.of("hierarchyId", hierarchyId))` | `POST …/dashboard-datasets/{id}/hierarchylinks` |
| Column aliases of a link | `client.saveHierarchyLinkAliases(linkId, Map.of("Region", "SalesRegion"))` | `PUT /dashboard/semantic/hierarchylinks/{id}/aliases` |
| Unlink | `client.unlinkHierarchy(linkId)` | `DELETE /dashboard/semantic/hierarchylinks/{id}` |

Access of this one dataset (an "Access" tab on the form):

| UI action | Java call | HTTP |
| --- | --- | --- |
| Who may use it | `client.getDatasetAccess(id)` | `GET /dashboard-datasets/{id}/access` |
| Save (replaces all) | `client.saveDatasetAccess(id, List.of(DatasetAccessGrant.role("Sales", DatasetAccessLevel.Use), DatasetAccessGrant.user("u-alice", DatasetAccessLevel.Manage)))` | `PUT /dashboard-datasets/{id}/access` |

## 9. Data connections

| UI action | Java call | HTTP |
| --- | --- | --- |
| List | `client.listDataSources()` | `GET /data-sources` |
| Connection types (PostgreSQL, SQL Server, MySQL) | `client.listDataSourceTypes()` | `GET /data-sources/types` |
| Open | `client.getDataSource(id)` | `GET /data-sources/{id}` |
| Test before saving | `client.testDataSourceSettings(DataSourceRequest.postgreSql("Sales DB", "db.local", 5432, "sales", "reader", password))` | `POST /data-sources/test` |
| Create | `client.createDataSource(DataSourceRequest.postgreSql("Sales DB", "db.local", 5432, "sales", "reader", password)).asText()` | `POST /data-sources` |
| Update | `client.updateDataSource(id, DataSourceRequest.sqlServer("Sales DB", "sql.local", 1433, "sales", "reader", password))` | `PUT /data-sources/{id}` |
| Test a saved connection | `client.testDataSource(id)` | `POST /data-sources/{id}/test` |
| Delete | `client.deleteDataSource(id)` | `DELETE /data-sources/{id}` |
| Browse tables, columns, joins, preview | same calls as page 8 (`listDataSourceObjects`, `listDataSourceColumns`, `listDataSourceRelationships`, `previewDataSourceObject`) | |
| Who may use it | `client.getDataSourcePermissions(id)` | `GET /data-sources/{id}/permissions` |
| Save who may use it | `client.saveDataSourcePermissions(id, List.of(Map.of("principalType", 1, "principalId", "Sales")))` | `PUT /data-sources/{id}/permissions` |

The password is sent on create and update only. Dashboard never returns it.

## 10. Filters

| UI action | Java call | HTTP |
| --- | --- | --- |
| List | `client.listFilters("SALES", PageQuery.of(20, skip))` | `GET /dashboard-filters` |
| Open | `client.getFilter(id)` | `GET /dashboard-filters/{id}` |
| Dataset for a dropdown filter | `client.listDatasets(PageQuery.of(50, 0))`, then `client.getDataset(datasetId)` for its fields | |
| Preview the values | `client.getDatasetDropdownOptions(datasetId, DropdownQuery.fields("Region", "Region"))` | `GET /dashboard-datasets/{id}/dropdown-options` |
| Create a dropdown filter | `client.createFilter(FilterRequest.dropdown("REGION", "Region", "Region", datasetId, "Region", "Region")).asText()` | `POST /dashboard-filters` |
| Create a text filter | `client.createFilter(FilterRequest.text("CUSTOMER", "Customer", "Customer"))` | `POST /dashboard-filters` |
| Update | `client.updateFilter(id, filterRequest)` | `PUT /dashboard-filters/{id}` |
| Delete | `client.deleteFilter(id)` | `DELETE /dashboard-filters/{id}` |

## 11. Hierarchies

| UI action | Java call | HTTP |
| --- | --- | --- |
| List | `client.listHierarchies("SALES", PageQuery.of(20, skip))` | `GET /dashboard/semantic/hierarchies` |
| Open | `client.getHierarchy(id)` | `GET /dashboard/semantic/hierarchies/{id}` |
| Create (levels: Country → Region → City) | `client.createHierarchy(Map.of("code", "GEO", "hierarchyName", "Geography", "module", "SALES", "levels", levels)).asText()` | `POST /dashboard/semantic/hierarchies` |
| Update | `client.updateHierarchy(id, body)` | `PUT /dashboard/semantic/hierarchies/{id}` |
| Delete | `client.deleteHierarchy(id)` | `DELETE /dashboard/semantic/hierarchies/{id}` |
| Check a dataset fits the hierarchy | `client.validateDatasetHierarchyLink(datasetId, id)` | `GET …/dashboard-datasets/{datasetId}/validate/{id}` |

## 12. Dashboard access (role based and user based)

Your own roles and users come from your own database. Only the grants live in the Dashboard.

| UI action | Java call | HTTP |
| --- | --- | --- |
| Left list: your roles and users | your own service | |
| Click a role or user: its grants | `client.getPrincipalAccess("Role", "Sales")` / `client.getPrincipalAccess("User", "u-alice")` | `GET /dashboard-access/{type}/{id}` |
| "Add dashboard" drawer | `client.listAllDashboards(PageQuery.of(take, skip))` + `client.getMyCapabilities()` (non-admins may grant only dashboards they own) | |
| "Add dataset" drawer | `client.listDatasets(PageQuery.of(take, skip))` | |
| Hidden-column picker | `client.getDataset(datasetId)` (its `fields`) | |
| Save (replaces the role's or user's grants) | `client.savePrincipalAccess("Role", "Sales", PrincipalAccessRequest.of(List.of(new DashboardGrantEntry(dashboardId, DashboardGrant.of(true, false, false, false, true, false))), List.of(DatasetGrantEntry.use(datasetId).withRowRule("Branch", "branchIds"))))` | `PUT /dashboard-access/{type}/{id}` |

Grant per dashboard instead of per role (a "Share" button on the dashboard list):

| UI action | Java call | HTTP |
| --- | --- | --- |
| Who has it | `client.getDashboardPermissions(dashboardId)` | `GET /dashboard/{id}/permissions` |
| Share | `client.shareDashboard(dashboardId, ShareRequest.of(ShareEntry.role("Sales", DashboardGrant.VIEW), ShareEntry.user("u-alice", DashboardGrant.ALL)))` | `POST /dashboard/{id}/share` |
| Remove | `client.unshareDashboard(dashboardId, UnshareRequest.role("Sales"))` | `DELETE /dashboard/{id}/share` |
| Datasets the dashboard needs (grant them too) | `client.getRequiredDatasets(Map.of("dashboardIds", List.of(dashboardId)))` | `POST /dashboard/required-datasets` |

Dataset grants on one dataset: `getDatasetAccess` / `saveDatasetAccess` (page 8).

## 13. Metrics (optional page)

| UI action | Java call | HTTP |
| --- | --- | --- |
| List | `client.listMetrics("SALES")` | `GET /dashboard/metrics` |
| Open | `client.getMetric(id)` | `GET /dashboard/metrics/{id}` |
| Create | `client.createMetric(Map.of("moduleCode", "SALES", "code", "TOTAL_SALES", "displayName", "Total sales", "datasetDefinitionId", datasetId, "valueField", "Amount", "aggregation", "SUM", "format", 1))` | `POST /dashboard/metrics` (sent as `{"metric": ...}`) |
| Update | `client.updateMetric(id, body)` | `PUT /dashboard/metrics/{id}` |
| Delete | `client.deleteMetric(id)` | `DELETE /dashboard/metrics/{id}` |

Metric widgets: `WidgetRequest.metric(...)` on page 4.

## 14. Drill paths (optional, inside the builder)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Drill paths of the dashboard | `client.listDrillPaths(dashboardId)` | `GET /dashboard/drillpaths?dashboardId=` |
| Create | `client.createDrillPath(Map.of("dashboardId", dashboardId, "name", "Region to city", "levelsJson", levelsJson))` | `POST /dashboard/drillpaths` |
| Update | `client.updateDrillPath(id, body)` | `PUT /dashboard/drillpaths/{id}` |
| Delete | `client.deleteDrillPath(id)` | `DELETE /dashboard/drillpaths/{id}` |

## 15. Versions (optional page)

| UI action | Java call | HTTP |
| --- | --- | --- |
| Version history | `client.listDashboardVersions(id)` | `GET /dashboard/{id}/versions` |
| Compare two versions | `client.compareDashboardVersions(id, 1, 2)` | `GET /dashboard/{id}/versions/compare?a=1&b=2` |
| Go back to a version | `client.rollbackDashboard(id, Map.of("dashboardId", id, "targetVersionNumber", 1))` | `POST /dashboard/{id}/rollback` |

## 16. Setup, scripts and other lists

| Use | Java call | HTTP |
| --- | --- | --- |
| Seed your modules once (TenantAdmin) | `client.seedModules(List.of(Map.of("code", "SALES", "name", "Sales"), Map.of("code", "HR", "name", "HR")))` | `PUT /modules` |
| Published dashboards of one module (no GLOBAL) | `client.listPublishedDashboards("SALES", PageQuery.of(20, 0))` | `GET /dashboard` |
| Active dashboards (dropdowns) | `client.listActiveDashboards()` | `GET /dashboard/active` |
| Dashboards by ids (favourites, recent) | `client.getDashboardsByIds(List.of(id1, id2))` | `GET /dashboard/ids?id=…&id=…` |
| Calls outside an HTTP request (scheduled jobs) | `client.forUser(new DashboardUser("u-admin", null, "Admin", List.of("Admin"), List.of("TenantAdmin"), "acme"))` | |

---

Body shapes for every `Map` above (all fields, required ones, enums as integers) are in `catalog/ENDPOINTS.md`. Method signatures are in `README.md` → Method reference.
