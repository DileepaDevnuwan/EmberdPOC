# OSOS Dashboard Host SDK for Java (Spring Boot 3)

`om.osos:osos-dashboard-host` connects your Spring Boot back end to the OSOS Dashboard service (`Dashboard.Web`).

The Dashboard screens run in your users' browser, but the browser never calls Dashboard.Web. Every screen call goes:

```
browser  ->  your back end (this library)  ->  Dashboard.Web
```

The library:

- gets a Dashboard token for the signed-in user (server to server, with your client id and secret), caches it per tenant and user, renews it before it expires, and retries once with a new token when Dashboard.Web answers 401;
- **Option B**: exposes one proxy route (`/osos-dashboard/api/v1/embed/**`, all methods) that forwards to Dashboard.Web;
- **Option A**: gives you an `OsosDashboardClient` bean if you prefer to write your own endpoints one by one.

The client secret and the Dashboard token never reach the browser and are never logged.

Requirements: Java 17+, Spring Boot 3.x (Spring MVC / servlet).

## 1. Add the dependency

```xml
<repositories>
    <repository>
        <id>nexus-releases</id>
        <url>https://nexus-repo-dev.gears-int.com/repository/maven-releases/</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>om.osos</groupId>
        <artifactId>osos-dashboard-host</artifactId>
        <version>1.2.0</version>
    </dependency>
</dependencies>
```

If the Nexus repository needs a login, put the credentials in `~/.m2/settings.xml` under a `<server>` with id `nexus-releases` (see section 7).

## 2. Configure `application.yml`

```yaml
osos:
  dashboard:
    base-url: https://osos-dashboard-sis.gears-int.com
    client-id: ${OSOS_DASHBOARD_CLIENT_ID}
    client-secret: ${OSOS_DASHBOARD_CLIENT_SECRET}
    route-prefix: /osos-dashboard/api/v1/embed
    token-refresh-seconds: 60
    proxy-enabled: true
    parameters:
      companyId: "17"
```

| Property | Default | Meaning |
| --- | --- | --- |
| `base-url` | none (required, turns the library on) | Dashboard.Web address |
| `client-id`, `client-secret` | none (required) | Your Dashboard client. Keep the secret in an environment variable or a secret store, never in Git. |
| `route-prefix` | `/osos-dashboard/api/v1/embed` | Where the proxy route (option B) listens in your app |
| `parameters` | empty | Dataset parameters. Sent in the token request and as the `X-Dashboard-Parameters` header on every call. The browser cannot set them. |
| `token-refresh-seconds` | `60` | Request a new token this many seconds before `expiresAt` |
| `proxy-enabled` | `true` | `false` turns off option B (use only `OsosDashboardClient`) |
| `connect-timeout-seconds` | `10` | Connect timeout to Dashboard.Web |
| `request-timeout-seconds` | `120` | Timeout for one call (exports can be slow) |

## 3. Write one class: who is the signed-in user

This is the only code you write. Return `null` when nobody is signed in: the proxy then answers 401.

```java
@Component
public class MyDashboardUserProvider implements OsosDashboardUserProvider {

    @Override
    public DashboardUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        AppUser user = session == null ? null : (AppUser) session.getAttribute("user");
        if (user == null) {
            return null;
        }
        return new DashboardUser(
                String.valueOf(user.getId()),
                user.getEmail(),
                user.getFullName(),
                user.getRoleNames(),
                List.of("Builder"),
                user.getTenantCode());
    }
}
```

With Spring Security you can read `SecurityContextHolder.getContext().getAuthentication()` instead of the session.

- `id`: your user id. The Dashboard Access page grants dashboards to it.
- `roles`: your role names. The Access page grants dashboards and datasets to them.
- `capabilities`: `Viewer` (default), `Builder`, `DatasetAdmin`, `ConnectionAdmin`, `TenantAdmin`.
- `tenantId`: optional. Your own tenant / company id (letters, digits, `.`, `_`, `-`). Users of different tenant ids see different dashboards, datasets and filters. Leave it `null` if your product has one tenant.

## 4. Option B: the proxy route (recommended)

Nothing more to write. Every call to `{route-prefix}/{path}?{query}` in your app is forwarded to `{base-url}/api/v1/embed/{path}?{query}`:

- forwarded: method (GET, POST, PUT, DELETE, PATCH), path, query string, body, `Content-Type`, `Accept`, `X-Dashboard-Module`;
- added: `Authorization: Bearer <dashboard token>` and `X-Dashboard-Parameters` (from config);
- never forwarded: the browser's own `Authorization`, `Cookie` and any other header;
- returned unchanged: status, body (streamed, binary safe for exports), `Content-Type`, `Content-Disposition`.

Protect the route with your normal login (for Spring Security, require authentication on `/osos-dashboard/**`). Dashboard.Web errors come back with their own status and body.

## 5. Option A: your own endpoints with `OsosDashboardClient`

Inject `OsosDashboardClient`. Each call uses the token of the user returned by your `OsosDashboardUserProvider` for the current request. Results are Jackson `JsonNode`.

```java
@RestController
@RequestMapping("/my-api/dashboards")
public class MyDashboardController {

    private final OsosDashboardClient dashboards;

    public MyDashboardController(OsosDashboardClient dashboards) {
        this.dashboards = dashboards;
    }

    @GetMapping
    public JsonNode list(@RequestParam(defaultValue = "0") int skip, @RequestParam(defaultValue = "20") int top) {
        return dashboards.listDashboards(PageQuery.of(top, skip));
    }

    @GetMapping("/{id}")
    public JsonNode get(@PathVariable String id) {
        return dashboards.getDashboard(id);
    }
}
```

Since version 1.2.0 the client can seed default dashboards into tenants with `importSeedPackage` (see "Seed default dashboards").

Since version 1.1.0 the client has one typed method for every Dashboard.Web embed endpoint (107 of 107, see the method reference below). The 1.0.0 method names still work: `getModules()` (= `listModules()`), `listDashboards(page)` (= `listAllDashboards(page)`), `listHubDashboards(moduleCode, page)` (= `getInsightHub(...)`), `getDashboard(id)` (= `getDashboard(id, false)`), `get(path)`, `send(...)` and `exchange(...)`.

### How the methods are shaped

- Method names are exactly the catalog names (`catalog/endpoints.json`).
- Parameters, in this order: route parameters (`String`), required query parameters (`boolean editMode`, `int a`, `List<String> ids` ...), optional query parameters (nullable `String`, `DropdownQuery` for dropdown endpoints, `PageQuery` for OData lists), then the body (`Object`).
- Every method that the catalog marks with the module header has a second overload with a trailing `String moduleHeader`; it is sent as `X-Dashboard-Module`. Without it, the client uses the module set with `client.withModule("SALES")`, or none (the tenant default). `getInsightHub(moduleCode, page)` sends `moduleCode` as the header too, as Dashboard.Web expects.
- A body can be a request record from `om.osos.dashboard.host.model`, a `Map`, a Jackson `JsonNode` (all written with Jackson), a JSON `String` or `byte[]`.
- `addWidget` / `updateWidget` send `{"widget": body}` and `createMetric` / `updateMetric` send `{"metric": body}`. A `Map` or `JsonNode` that is already wrapped, or a JSON `String`, is sent unchanged.
- `unshareDashboard(id, body)` sends a DELETE with a JSON body.
- `downloadExport(jobId)` returns `DashboardFile` (`content` bytes, `contentType`, `fileName` from `Content-Disposition`). `requestToken()` returns `DashboardToken` for the current user. Everything else returns `JsonNode` (`NullNode` for `204`; ids come back as text nodes, read them with `.asText()`).
- `PageQuery.of(top, skip)` builds OData paging (`$top`, `$skip`, `$count=true`); add `.withFilter("contains(tolower(name),'sales')")`, `.withOrderBy("Name")` or `.withJsonFilter(...)`. A `null` page sends `$top=50&$skip=0`. List responses are `{ "count": n, "items": [...], "favoriteIds": [...], "columns": [...] }`.
- When Dashboard.Web answers with an error, the client throws `OsosDashboardException` with Dashboard.Web's status, body and content type. The library's exception handler returns it to the browser unchanged.
- Outside an HTTP request (scheduled jobs), use `dashboards.forUser(new DashboardUser(...))`.

### Enums and request records

Dashboard.Web reads and writes enums as integers. Use the enums in `om.osos.dashboard.host.model` instead of numbers; each one serializes to its integer code (`Status.Active` → `0`, `PrincipalType.Role` → `1`, `DatasetAccessLevel.Use` → `0`, `DashboardExportFormat.Pdf` → `1` ...): `Status`, `PrincipalType`, `DatasetAccessLevel`, `DataSourceType`, `DatasetDbProvider`, `FieldDataType`, `FieldUsageType`, `FilterValueType`, `DateDefaultMode`, `WidgetMode`, `MetricFormat`, `DrillMode`, `DashboardExportFormat`, `DashboardExportStatus`, `DashboardPublishState`, `ConnectorType`, `DataSourceSslMode`, `DataSourceStatus`, `DataSourcePrincipalType`, `DataShape`, `LimitPolicy`.

Request records (null fields are left out of the JSON) for the main writes:

| Record | Used by |
| --- | --- |
| `DataSourceRequest.postgreSql(...)` / `.sqlServer(...)` | `createDataSource`, `updateDataSource`, `testDataSourceSettings` |
| `DatasetRequest.directSql(...)` + `DatasetField.dimension(...)` / `.metric(...)` | `saveNewDataset`, `saveExistingDataset` (field types are sent as strings, as this endpoint expects) |
| `FilterRequest.dropdown(...)` / `.text(...)` | `createFilter`, `updateFilter` |
| `DashboardRequest.of(code, name, moduleCode)` | `createDashboard`, `updateDashboard` |
| `WidgetRequest.raw(...)` / `.metric(...)` + `WidgetConfig.of(...)` | `addWidget`, `updateWidget` |
| `WidgetDataRequest.all()` / `.filtered(...)` | `getWidgetData` |
| `PublishRequest.of(changeNote)` | `publishDashboard` |
| `PrincipalAccessRequest.of(...)` + `DashboardGrantEntry`, `DatasetGrantEntry` | `savePrincipalAccess` |
| `DatasetAccessGrant.role(...)` / `.user(...)` | `saveDatasetAccess` (as a `List`) |
| `ShareRequest.of(ShareEntry.role(...), ShareEntry.user(...))`, `UnshareRequest` | `shareDashboard`, `unshareDashboard` |
| `ExportRequest.fullDashboard(format)` / `.widgets(...)` | `createExport` |

`DashboardGrant` builds the 6-character dashboard grant string (`VIEW` = `"100000"`, `ALL` = `"111111"`, or `DashboardGrant.of(view, edit, delete, share, export, clone)`). Other writes take a `Map` or `JsonNode` shaped as in the catalog.

### How roles and users from `OsosDashboardUserProvider` drive access

- The `DashboardUser` your provider returns is put into the user's Dashboard token: `id` becomes the product user id, `roles` become role claims, `capabilities` the allowed actions, `tenantId` the data partition.
- A grant to `PrincipalType.Role` + `"Sales"` matches every user whose `roles` contain exactly `"Sales"` (case-sensitive). Role membership lives only in your app: change a user's roles and the next token carries them.
- A grant to `PrincipalType.User` + `"u-alice"` uses your own user id; Dashboard.Web maps it to its internal id.
- A user sees a published dashboard when he owns it or has a grant for his id or one of his roles; opening it needs the View bit; each widget also needs dataset `Use` for him or his role.
- Capabilities are not hierarchical: send `["Viewer"]` for viewers, `["Viewer", "Builder"]` for builders, `["TenantAdmin"]` for the admin that sets everything up.

### End-to-end example

```java
OsosDashboardClient admin = dashboards
        .forUser(new DashboardUser("u-admin", null, "Admin", List.of("Admin"), List.of("TenantAdmin"), "acme"))
        .withModule("DEFAULT");

String dataSourceId = admin.createDataSource(
        DataSourceRequest.postgreSql("Sales DB", "db.acme.local", 5432, "sales", "report_reader", secret)).asText();
admin.testDataSource(dataSourceId);
JsonNode tables = admin.listDataSourceObjects(dataSourceId);

String datasetId = admin.saveNewDataset(DatasetRequest.directSql("SALES_ORDERS", "Sales orders", dataSourceId,
        "SELECT region AS \"Region\", amount AS \"Amount\" FROM orders",
        List.of(DatasetField.dimension("Region", "Region", FieldDataType.String),
                DatasetField.metric("Amount", "Amount", FieldDataType.Number)))).asText();

String filterId = admin.createFilter(
        FilterRequest.dropdown("REGION", "Region", "Region", datasetId, "Region", "Region")).asText();

String dashboardId = admin.createDashboard(DashboardRequest.of("SALES_OVERVIEW", "Sales overview", "DEFAULT")).asText();
String widgetId = admin.addWidget(WidgetRequest.raw(dashboardId, "Sales by region", "BAR_VERTICAL", datasetId,
        WidgetConfig.of("Region", "Amount", "SUM"))).asText();
JsonNode data = admin.getWidgetData(widgetId, WidgetDataRequest.all());
admin.publishDashboard(dashboardId, PublishRequest.of("First release"));

PrincipalAccessRequest viewOnly = PrincipalAccessRequest.of(
        List.of(DashboardGrantEntry.view(dashboardId)),
        List.of(DatasetGrantEntry.use(datasetId)));
admin.savePrincipalAccess(PrincipalType.Role, "Sales", viewOnly);
admin.savePrincipalAccess(PrincipalType.User, "u-alice", viewOnly);

OsosDashboardClient bob = dashboards
        .forUser(new DashboardUser("u-bob", null, "Bob", List.of("Sales"), List.of("Viewer"), "acme"))
        .withModule("DEFAULT");
JsonNode hub = bob.getInsightHub("DEFAULT", PageQuery.of(20, 0));
JsonNode dashboard = bob.getDashboard(dashboardId, false);

String jobId = admin.createExport(dashboardId, ExportRequest.fullDashboard(DashboardExportFormat.Excel))
        .path("id").asText();
if (admin.getExport(jobId).path("status").asInt() == DashboardExportStatus.Completed.code()) {
    DashboardFile file = admin.downloadExport(jobId);
}
```

`savePrincipalAccess` replaces every grant of that role or user: read the current list with `getPrincipalAccess` first and send the full list. `shareDashboard` + `saveDatasetAccess` are the per-object alternative.

### Seed default dashboards

A seed package is a JSON file with `connections` (each has a `key` and a suggested `code`), `modules` and the dashboards. `importSeedPackage` uploads the file to `POST /api/v1/seed-packages/import` with the configured client id and secret, and creates the default dashboards in each tenant. Every tenant must map every connection key of the package, either to an existing data source `code` of that tenant or to a `new` connection.

```java
SeedPackage seedPackage = SeedPackage.fromFile(Path.of("seed/hr-overview.json"), mapper);
seedPackage.connectionKeys();
seedPackage.connectionCodes();
seedPackage.modules();

SeedImportResult result = client.importSeedPackage(seedPackage, List.of(
        new SeedTenant("tenanta", List.of(SeedConnection.existing("conn-1", "HR_DB"))),
        new SeedTenant("tenantb", List.of(SeedConnection.create("conn-1",
                SeedNewConnection.of("HR_DB", "HR DB", ConnectorType.MySql, "db.example.com", 3306, "hr", "user", "secret"))))));
result.results().forEach(row -> System.out.println(row.tenantId() + " " + row.status() + " " + row.dashboardId()));
```

A 400, 401, 403 or 429 answer throws `OsosDashboardException` (`getStatus()`; the message holds the server's `errors`). Runnable sample: `host-samples/java/src/main/java/om/osos/poc/SeedImportSample.java`.

### Method reference

Generated from `catalog/endpoints.json` by `node tools/generate-endpoints.mjs` (which also generates `DashboardEndpoints.java`, the enums and `EndpointRoutingTest`). Methods marked "Module overload" also exist with a trailing `String moduleHeader`.

<!-- method-reference:start -->
| Area | Method | HTTP | Path | Body | Returns | Module overload |
| --- | --- | --- | --- | --- | --- | --- |
| Config/Session | `requestToken()` | POST | `/token` | EmbedTokenRequest | DashboardToken | no |
| Config/Session | `getConfig()` | GET | `/config` | - | JsonNode | no |
| Config/Session | `getMyCapabilities()` | GET | `/me/capabilities` | - | JsonNode | no |
| Modules | `listModules()` | GET | `/modules` | - | JsonNode | no |
| Modules | `seedModules(Object body)` | PUT | `/modules` | ExternalModuleSeed[] (JSON array) | JsonNode | no |
| DataSources | `listDataSourceTypes()` | GET | `/data-sources/types` | - | JsonNode | yes |
| DataSources | `listDataSources()` | GET | `/data-sources` | - | JsonNode | yes |
| DataSources | `getDataSource(String id)` | GET | `/data-sources/{id}` | - | JsonNode | yes |
| DataSources | `createDataSource(Object body)` | POST | `/data-sources` | SaveDataSourceDto | JsonNode | yes |
| DataSources | `updateDataSource(String id, Object body)` | PUT | `/data-sources/{id}` | SaveDataSourceDto | JsonNode | yes |
| DataSources | `deleteDataSource(String id)` | DELETE | `/data-sources/{id}` | - | JsonNode | yes |
| DataSources | `testDataSourceSettings(Object body)` | POST | `/data-sources/test` | SaveDataSourceDto | JsonNode | yes |
| DataSources | `testDataSource(String id)` | POST | `/data-sources/{id}/test` | - | JsonNode | yes |
| DataSources | `listDataSourceObjects(String id)` | GET | `/data-sources/{id}/objects` | - | JsonNode | yes |
| DataSources | `listDataSourceColumns(String id, String name, String schema)` | GET | `/data-sources/{id}/columns` | - | JsonNode | yes |
| DataSources | `listDataSourceRelationships(String id)` | GET | `/data-sources/{id}/relationships` | - | JsonNode | yes |
| DataSources | `previewDataSourceObject(String id, Object body)` | POST | `/data-sources/{id}/preview` | DataSourcePreviewRequestDto | JsonNode | yes |
| DataSources | `getDataSourcePermissions(String id)` | GET | `/data-sources/{id}/permissions` | - | JsonNode | yes |
| DataSources | `saveDataSourcePermissions(String id, Object body)` | PUT | `/data-sources/{id}/permissions` | DataSourcePermissionDto[] (JSON array) | JsonNode | yes |
| DataSources | `renderQueryDesign(String id, Object body)` | POST | `/data-source-queries/{id}/design/render` | RenderQueryDesignRequest | JsonNode | yes |
| DataSources | `validateQueryFormula(String id, Object body)` | POST | `/data-source-queries/{id}/design/validate-formula` | ValidateFormulaRequest | JsonNode | yes |
| DataSources | `previewDataSourceQuery(String id, Object body)` | POST | `/data-source-queries/{id}/preview` | DataSourceQueryRequest | JsonNode | yes |
| DataSources | `describeDataSourceQuery(String id, Object body)` | POST | `/data-source-queries/{id}/describe` | DataSourceQueryRequest | JsonNode | yes |
| Datasets | `listDatasets(PageQuery page)` | GET | `/dashboard-datasets` | - | JsonNode | yes |
| Datasets | `getDataset(String id)` | GET | `/dashboard-datasets/{id}` | - | JsonNode | yes |
| Datasets | `createDataset(Object body)` | POST | `/dashboard-datasets` | CreateDatasetDefinitionDto | JsonNode | yes |
| Datasets | `updateDataset(String id, Object body)` | PUT | `/dashboard-datasets/{id}` | UpdateDatasetDefinitionDto | JsonNode | yes |
| Datasets | `deleteDataset(String id)` | DELETE | `/dashboard-datasets/{id}` | - | JsonNode | yes |
| Datasets | `detectDatasetFields(String id)` | GET | `/dashboard-datasets/{id}/detect-fields` | - | JsonNode | yes |
| Datasets | `addDatasetField(String id, Object body)` | POST | `/dashboard-datasets/{id}/fields` | AddDatasetFieldDto | JsonNode | yes |
| Datasets | `updateDatasetField(String fieldId, Object body)` | PUT | `/dashboard-datasets/fields/{fieldId}` | UpdateDatasetFieldDto | JsonNode | yes |
| Datasets | `deleteDatasetField(String fieldId)` | DELETE | `/dashboard-datasets/fields/{fieldId}` | - | JsonNode | yes |
| Datasets | `saveDatasetParameters(String id, Object body)` | PUT | `/dashboard-datasets/{id}/parameters` | DatasetParameterDto[] (JSON array) | JsonNode | yes |
| Datasets | `getDatasetDropdownValues(String id, String valueField, String labelField)` | GET | `/dashboard-datasets/{id}/dropdown-values` | - | JsonNode | yes |
| Datasets | `getDatasetDropdownOptions(String id, DropdownQuery options)` | GET | `/dashboard-datasets/{id}/dropdown-options` | - | JsonNode | yes |
| Datasets | `saveNewDataset(Object body)` | POST | `/dashboard-datasets/save` | SaveDatasetDefinitionDto | JsonNode | yes |
| Datasets | `saveExistingDataset(Object body)` | PUT | `/dashboard-datasets/save` | SaveDatasetDefinitionDto | JsonNode | yes |
| Datasets | `previewDatasetAs(String id, Object body)` | POST | `/dashboard-datasets/{id}/preview-as` | PreviewDatasetAsRequest | JsonNode | yes |
| Filters | `listFilters(String moduleScope, PageQuery page)` | GET | `/dashboard-filters` | - | JsonNode | yes |
| Filters | `getFilter(String id)` | GET | `/dashboard-filters/{id}` | - | JsonNode | yes |
| Filters | `createFilter(Object body)` | POST | `/dashboard-filters` | CreateDashboardFilterDefinitionDto | JsonNode | yes |
| Filters | `updateFilter(String id, Object body)` | PUT | `/dashboard-filters/{id}` | UpdateDashboardFilterDefinitionDto | JsonNode | yes |
| Filters | `deleteFilter(String id)` | DELETE | `/dashboard-filters/{id}` | - | JsonNode | yes |
| Filters | `getFilterDropdownValues(String id)` | GET | `/dashboard-filters/{id}/dropdown-values` | - | JsonNode | yes |
| Filters | `getFilterDropdownOptions(String id, DropdownQuery options)` | GET | `/dashboard-filters/{id}/dropdown-options` | - | JsonNode | yes |
| Hierarchies | `listHierarchies(String module, PageQuery page)` | GET | `/dashboard/semantic/hierarchies` | - | JsonNode | yes |
| Hierarchies | `listActiveHierarchies(String module)` | GET | `/dashboard/semantic/hierarchies/active` | - | JsonNode | yes |
| Hierarchies | `getHierarchy(String id)` | GET | `/dashboard/semantic/hierarchies/{id}` | - | JsonNode | yes |
| Hierarchies | `createHierarchy(Object body)` | POST | `/dashboard/semantic/hierarchies` | CreateHierarchyDto | JsonNode | yes |
| Hierarchies | `updateHierarchy(String id, Object body)` | PUT | `/dashboard/semantic/hierarchies/{id}` | UpdateHierarchyDto | JsonNode | yes |
| Hierarchies | `deleteHierarchy(String id)` | DELETE | `/dashboard/semantic/hierarchies/{id}` | - | JsonNode | yes |
| Hierarchies | `getDatasetHierarchyLinkMap(String datasetId)` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/linkmap` | - | JsonNode | yes |
| Hierarchies | `validateDatasetHierarchyLink(String datasetId, String hierarchyId)` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | - | JsonNode | yes |
| Hierarchies | `linkHierarchyToDataset(String datasetId, Object body)` | POST | `/dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks` | DatasetHierarchyLinkRequest | JsonNode | yes |
| Hierarchies | `saveHierarchyLinkAliases(String id, Object body)` | PUT | `/dashboard/semantic/hierarchylinks/{id}/aliases` | map<string,string\|null> | JsonNode | yes |
| Hierarchies | `unlinkHierarchy(String id)` | DELETE | `/dashboard/semantic/hierarchylinks/{id}` | - | JsonNode | yes |
| DrillPaths | `listDrillPaths(String dashboardId)` | GET | `/dashboard/drillpaths` | - | JsonNode | yes |
| DrillPaths | `createDrillPath(Object body)` | POST | `/dashboard/drillpaths` | CreateDrillDownPathCommand | JsonNode | yes |
| DrillPaths | `updateDrillPath(String id, Object body)` | PUT | `/dashboard/drillpaths/{id}` | UpdateDrillDownPathCommand | JsonNode | yes |
| DrillPaths | `deleteDrillPath(String id)` | DELETE | `/dashboard/drillpaths/{id}` | - | JsonNode | yes |
| Metrics | `listMetrics(String moduleCode)` | GET | `/dashboard/metrics` | - | JsonNode | yes |
| Metrics | `getMetric(String id)` | GET | `/dashboard/metrics/{id}` | - | JsonNode | yes |
| Metrics | `createMetric(Object body)` | POST | `/dashboard/metrics` | CreateMetricCommand (sent as {"metric":...}) | JsonNode | yes |
| Metrics | `updateMetric(String id, Object body)` | PUT | `/dashboard/metrics/{id}` | UpdateMetricCommand (sent as {"metric":...}) | JsonNode | yes |
| Metrics | `deleteMetric(String id)` | DELETE | `/dashboard/metrics/{id}` | - | JsonNode | yes |
| Dashboards | `getDashboard(String id, boolean editMode)` | GET | `/dashboard/{id}` | - | JsonNode | yes |
| Dashboards | `createDashboard(Object body)` | POST | `/dashboard` | CreateDashboardDto | JsonNode | yes |
| Dashboards | `updateDashboard(String id, Object body)` | PUT | `/dashboard/{id}` | UpdateDashboardDto | JsonNode | yes |
| Dashboards | `deleteDashboard(String id)` | DELETE | `/dashboard/{id}` | - | JsonNode | yes |
| Dashboards | `cloneDashboard(Object body)` | POST | `/dashboard/child` | CreateChildDashboardDto | JsonNode | yes |
| Dashboards | `saveDashboardLayout(String id, Object body)` | PUT | `/dashboard/{id}/layout` | SaveLayoutCommand | JsonNode | yes |
| Dashboards | `saveDashboard(String id, Object body)` | PUT | `/dashboard/{id}/save` | SaveDashboardDto | JsonNode | yes |
| Dashboards | `shareDashboard(String id, Object body)` | POST | `/dashboard/{id}/share` | ShareDashboardCommand | JsonNode | yes |
| Dashboards | `unshareDashboard(String id, Object body)` | DELETE | `/dashboard/{id}/share` | UnshareDashboardCommand | JsonNode | yes |
| Dashboards | `getDashboardPermissions(String id)` | GET | `/dashboard/{id}/permissions` | - | JsonNode | yes |
| Dashboards | `checkDashboardNameExists(String name, String excludeId)` | GET | `/dashboard/validator/name/{name}` | - | JsonNode | yes |
| Dashboards | `getRequiredDatasets(Object body)` | POST | `/dashboard/required-datasets` | GetRequiredDatasetsQuery | JsonNode | yes |
| Dashboards | `publishDashboard(String id, Object body)` | POST | `/dashboard/{id}/publish` | PublishDashboardCommand | JsonNode | yes |
| Dashboards | `rollbackDashboard(String id, Object body)` | POST | `/dashboard/{id}/rollback` | RollbackDashboardCommand | JsonNode | yes |
| Dashboards | `listDashboardVersions(String id)` | GET | `/dashboard/{id}/versions` | - | JsonNode | yes |
| Dashboards | `compareDashboardVersions(String id, int a, int b)` | GET | `/dashboard/{id}/versions/compare` | - | JsonNode | yes |
| Dashboards | `getAssignedFilters(String id)` | GET | `/dashboard/{id}/assigned-filters` | - | JsonNode | yes |
| Dashboards | `saveAssignedFilters(String id, Object body)` | PUT | `/dashboard/{id}/assigned-filters` | AssignedFilterDto[] (JSON array) | JsonNode | yes |
| Widgets | `listChartTemplates()` | GET | `/dashboard/charttemplates` | - | JsonNode | yes |
| Widgets | `getWidgetDataBatch(Object body)` | POST | `/dashboard/widgets/data` | WidgetDataBatchItem[] (JSON array) | JsonNode | yes |
| Widgets | `addWidget(Object body)` | POST | `/dashboard/widgets` | AddWidgetCommand (sent as {"widget":...}) | JsonNode | yes |
| Widgets | `updateWidget(String id, Object body)` | PUT | `/dashboard/widgets/{id}` | UpdateWidgetCommand (sent as {"widget":...}) | JsonNode | yes |
| Widgets | `deleteWidget(String id)` | DELETE | `/dashboard/widgets/{id}` | - | JsonNode | yes |
| Widgets | `getWidgetData(String id, Object body)` | POST | `/dashboard/widgets/{id}/data` | WidgetDataRequest (optional, may be empty/null) | JsonNode | yes |
| Widgets | `drillDownWidget(String id, Object body)` | POST | `/dashboard/widgets/{id}/drilldown` | DrillDownRequest | JsonNode | yes |
| Widgets | `getWidgetDrillableFields(String id)` | GET | `/dashboard/widgets/{id}/drillable-fields` | - | JsonNode | yes |
| Widgets | `getWidgetHierarchyFieldMap(String id, String hierarchyId)` | GET | `/dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | - | JsonNode | yes |
| Widgets | `crossDrillDownWidget(String id, Object body)` | POST | `/dashboard/widgets/{id}/crossdrilldown` | CrossHierarchyDrillRequest | JsonNode | yes |
| Export | `createExport(String id, Object body)` | POST | `/dashboard/{id}/exports` | CreateDashboardExportDto | JsonNode | yes |
| Export | `listMyExports()` | GET | `/dashboard/exports` | - | JsonNode | yes |
| Export | `getExport(String jobId)` | GET | `/dashboard/exports/{jobId}` | - | JsonNode | yes |
| Export | `downloadExport(String jobId)` | GET | `/dashboard/exports/{jobId}/download` | - | DashboardFile | yes |
| Export | `dismissExport(String jobId)` | DELETE | `/dashboard/exports/{jobId}` | - | JsonNode | yes |
| Access | `getPrincipalAccess(String principalType, String principalId)` | GET | `/dashboard-access/{principalType}/{principalId}` | - | JsonNode | yes |
| Access | `savePrincipalAccess(String principalType, String principalId, Object body)` | PUT | `/dashboard-access/{principalType}/{principalId}` | SavePrincipalAccessCommand | JsonNode | yes |
| Access | `getDatasetAccess(String id)` | GET | `/dashboard-datasets/{id}/access` | - | JsonNode | yes |
| Access | `saveDatasetAccess(String id, Object body)` | PUT | `/dashboard-datasets/{id}/access` | DatasetAccessGrantDto[] (JSON array) | JsonNode | yes |
| Hub/lists | `listPublishedDashboards(String moduleCode, PageQuery page)` | GET | `/dashboard` | - | JsonNode | yes |
| Hub/lists | `getInsightHub(String moduleCode, PageQuery page)` | GET | `/dashboard/hub` | - | JsonNode | yes |
| Hub/lists | `listAllDashboards(PageQuery page)` | GET | `/dashboard/all` | - | JsonNode | yes |
| Hub/lists | `listActiveDashboards()` | GET | `/dashboard/active` | - | JsonNode | yes |
| Hub/lists | `getDashboardsByIds(List<String> ids)` | GET | `/dashboard/ids` | - | JsonNode | yes |
<!-- method-reference:end -->

## 6. Browser side

The Dashboard elements (`@osos/dashboard-js`) never call a URL. They fire an `osos-request` event and your page forwards it to your back end:

```html
<script>
  document.addEventListener('osos-request', e => {
    const { method, path, body, reply, fail } = e.detail;
    fetch('/osos-dashboard/api/v1/embed' + path, {
      method,
      headers: { 'Content-Type': 'application/json' },
      credentials: 'same-origin',
      body: body === undefined ? undefined : JSON.stringify(body),
    })
      .then(r => (r.ok ? r.json() : Promise.reject(r)))
      .then(reply, fail);
  });
</script>
```

Send `X-Dashboard-Module: <module code>` when a screen belongs to one of your modules (for example the Insight Hub). The full endpoint list is in the `@osos/dashboard` README, sections 5 and 6.

## 7. Publish a new version to Nexus (OSOS team)

The `pom.xml` already has:

```xml
<distributionManagement>
    <repository>
        <id>nexus-releases</id>
        <url>https://nexus-repo-dev.gears-int.com/repository/maven-releases/</url>
    </repository>
</distributionManagement>
```

Credentials go only in `~/.m2/settings.xml`, never in the pom:

```xml
<settings>
  <servers>
    <server>
      <id>nexus-releases</id>
      <username>YOUR_NEXUS_USER</username>
      <password>YOUR_NEXUS_PASSWORD</password>
    </server>
  </servers>
</settings>
```

Then, from this folder:

```bash
mvn clean deploy
```

`maven-releases` does not accept the same version twice: raise `<version>` in `pom.xml` before each release.

## 8. Sample app

`sample-app/` is a small Spring Boot app that uses the library. Its `DemoUserProvider` reads the user from the `X-Demo-User` and `X-Demo-Tenant` headers to keep the demo short; a real app reads its own session.

```bash
mvn install                       # in this folder, installs the library locally
cd sample-app
mvn package
OSOS_DASHBOARD_URL=http://localhost:5161 \
OSOS_DASHBOARD_CLIENT_SECRET=... \
java -jar target/osos-dashboard-host-sample-1.0.0.jar

curl -H "X-Demo-User: u1" -H "X-Demo-Tenant: t1" http://localhost:8085/osos-dashboard/api/v1/embed/config
curl -H "X-Demo-User: u1" -H "X-Demo-Tenant: t1" http://localhost:8085/my-api/dashboards
```
