# Dashboard.Web embed API — endpoint catalog

Source of truth: `Dashboard.Application/Endpoints/External/*.cs`, `Connectors.Application/Endpoints/External/EmbedDataSourceEndpoints.cs`, `Dashboard.Web/Embed/*.cs`, `DashboardCapabilityRules`, plus every command/query/DTO record they bind. Machine-readable twin: `endpoints.json` (same content).

## Conventions every client must follow

- **Base path**: every `path` below is relative to `{DASHBOARD_URL}/api/v1/embed` (with `Dashboard:PathBase` prepended if the service is hosted under one). The token call is `POST /api/v1/embed/token`.
- **JSON**: System.Text.Json web defaults: property names are **camelCase**, matching is case-insensitive on input. **Enums are integers** (no string enum converter). Dates are ISO 8601 (`DateTimeOffset` with offset; `DateTime` without).
- **Wrapped bodies**: `addWidget` / `updateWidget` take `{"widget":{...}}`; `createMetric` / `updateMetric` take `{"metric":{...}}`. All other bodies are the DTO itself (or a bare JSON array / object where the table says so).
- **Route id wins**: when a body also has an id field (`id`, `dashboardId`, `widgetId`, `fieldId`, `principalType`/`principalId` ...) the server overwrites it with the route value. Clients may send it or omit it.
- **"required"** in the tables = non-nullable without a default in the C# record and/or enforced by a FluentValidation rule. The JSON binder does not reject a missing property by itself; a missing non-nullable property becomes its default (0, false, empty GUID), which validation or business rules then reject.
- **Unit responses**: commands that return MediatR `Unit` answer `200` with body `{}`.
- **Ids**: GUIDs as JSON strings. Create endpoints that return `201` also send a `Location` header; the body is the new id as a JSON string (`"6f1c..."`).
- **Lists with OData** (`listDatasets`, `listFilters`, `listHierarchies`, `listPublishedDashboards`, `getInsightHub`, `listAllDashboards`) read `$top` (default **10**), `$skip`, `$orderby` (default `CreatedDate desc`), `$filter`, `$jsonFilter`. `$count` is ignored (count is always returned). Response: `{ count, items, favoriteIds, columns }`.
- **Required query params**: a non-nullable query parameter that is missing answers `400` (e.g. `editMode` on `getDashboard`, `moduleCode` on `getInsightHub`, `dashboardId` on `listDrillPaths`, `a`/`b` on `compareDashboardVersions`, `name` on `listDataSourceColumns`). Array query params repeat the key (`?id=a&id=b`, `?values=x&values=y`).

## Headers

| Header | Where | Meaning |
| --- | --- | --- |
| `Authorization: Bearer <token>` | every call except `requestToken` | Dashboard token from `POST /token` (HS256, default 15 min). |
| `X-Dashboard-Module: <code>` | every call except `/token`, `/config`, `/me/capabilities`, `/modules` (`needsModuleHeader=true`) | Module of the call. **Optional**: missing = the tenant's default module. Unknown or inactive code = `400 UnknownModule`. Scopes reads (dashboards and metrics of that module + GLOBAL; datasets/filters with moduleScope = module, `ALL` or null; hierarchies of module + GLOBAL) and stamps new dashboards/metrics/hierarchies with the module (dashboards with `moduleCode:"GLOBAL"` stay global). |
| `X-Dashboard-Parameters: {"name":"value",...}` | any data call (widget data, drill, previews, dropdowns, export) | JSON object (max 8192 chars, scalar values only) of dataset query parameter values. Overrides values baked into the token (`parameters` of the token request). Invalid JSON = 400. |
| `Content-Type: application/json` | calls with a body | |

## Capabilities (from `DashboardCapabilityRules`)

`TenantAdmin` passes every check. Otherwise the token must contain the exact capability below — capabilities are **not hierarchical** (`["Builder"]` alone fails every GET because GETs need `Viewer`; a token with no capabilities is `Viewer` only).

- GET/HEAD and the "read POSTs" (path ends with `/data`, `/drilldown`, `/crossdrilldown`, `/exports`, `/required-datasets`, `/preview`, `/describe`, `/design/render`, `/design/validate-formula`) → `Viewer`, except below.
- `/data-sources*` and `/data-source-queries/*`: reads → `DatasetAdmin`, writes → `ConnectionAdmin`.
- `/dashboard-access*` (read and write) → `DatasetAdmin`.
- `DELETE /dashboard/exports/{jobId}` → `Viewer`.
- `PUT /modules` → `TenantAdmin`.
- Writes under `/dashboard-datasets`, `/dashboard/metrics`, `/dashboard/semantic` → `DatasetAdmin`.
- Every other write (dashboards, widgets, layout, publish, share, drill paths, **filters**) → `Builder`.

The capability is only the first gate: handlers then check dashboard grants (View/Edit/Delete/Share/Export/Clone, owner) and dataset grants (Use/Manage/Owner). Licence features also gate routes: Export (exports + hubs), Datasets/Connectors (data sources, dataset writes), Builder, RowSecurity (dataset grants with a row rule), MySql (MySQL data sources), `MaxDashboards` on create.

Errors: `400` validation (`{title, errors}` problem details or `{message}`), `401` bad/expired token, `403` capability/grant/licence (`ForbiddenException` message), `404` `{"title":"NotFound","detail":"The item was not found."}`.

## Counts

| Area | Endpoints |
| --- | --- |
| Config/Session | 3 |
| Modules | 2 |
| DataSources | 18 |
| Datasets | 15 |
| Filters | 7 |
| Hierarchies | 11 |
| DrillPaths | 4 |
| Metrics | 5 |
| Dashboards | 18 |
| Widgets | 10 |
| Export | 5 |
| Access | 4 |
| Hub/lists | 5 |
| **Total** | **107** |

## Enums (sent and returned as integers)

| Enum | Values |
| --- | --- |
| Status | Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, Purged=8, Draft=9, Approved=10, Terminated=11, Amended=12, Renewed=13, Addended=14, Extended=15, Superseded=16, TerminationApproved=17, AutoCancelled=18, NotConfigured=19, Cancelled=20, Pending=21, ReferBack=22, Completed=23, Linked=24, Confirmed=25 |
| PrincipalType | User=0, Role=1 |
| DatasetAccessLevel | Use=0, Manage=1, Owner=2 |
| DataSourceType | OwnDataset=0, DirectSql=1, ApiEndpoint=2, CustomFile=3 |
| DatasetDbProvider | PostgreSQL=0, SqlServer=1, MySql=2 |
| FieldDataType | String=0, Number=1, Boolean=2, DateTime=3, Date=4, Json=5, Guid=6 |
| FieldUsageType | Metric=0, Dimension=1, Both=2 |
| FilterValueType | String=0, Number=1, Boolean=2, Period=3, Dropdown=4 |
| DateDefaultMode | None=0, Today=1, RelativeRange=2, Offset=3, CustomFixed=4 |
| WidgetMode | Raw=0, Metric=1 |
| MetricFormat | Number=0, Currency=1, Percent=2, Days=3, Ratio=4 |
| DrillMode | SingleHierarchy=0, Pivot=1, MultiAxis=2 |
| DashboardExportFormat | Excel=0, Pdf=1, Png=2 |
| DashboardExportStatus | Queued=0, Running=1, Completed=2, Failed=3, Denied=4, Rejected=5, Expired=6 |
| DashboardPublishState | Draft=0, Published=1 |
| ConnectorType | PostgreSql=0, SqlServer=1, MySql=2 |
| DataSourceSslMode | Preferred=0, Required=1, Disabled=2 |
| DataSourceStatus | Untested=0, Connected=1, Failed=2 |
| DataSourcePrincipalType | User=0, Role=1 |
| DataShape | Xy=0, Slice=1, Series=2, Scatter=3, Radar=4, Heatmap=5, Tree=6, Sankey=7, Ohlc=8, Geo=9, Table=10 |
| LimitPolicy | None=0, TopN=1, Sample=2, Paginate=3 |

**Dashboard grant string**: Dashboard grant string: exactly 6 chars of 0/1, one per DashboardGrant position: [0]=View [1]=Edit [2]=Delete [3]=Share [4]=Export [5]=Clone. "100000" = view only, "111111" = everything. Pattern ^[01]{6}$.

## Config/Session

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `requestToken` | POST | `/token` | none (anonymous, client id/secret) | no | 200 |
| `getConfig` | GET | `/config` | Viewer | no | 200 |
| `getMyCapabilities` | GET | `/me/capabilities` | Viewer | no | 200 |

### requestToken — `POST /token`

Body: **EmbedTokenRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `clientId` | string | yes | Tenant client id from the CentralHub licence. |
| `clientSecret` | string | yes | Tenant client secret. Server-to-server only. |
| `user` | EmbedTokenUser | yes | The signed-in product user. |
| `user.id` | string | yes | Product's own user id. Becomes the token's ext_user_id; mapped to a Dashboard user GUID (token sub / user_id). |
| `user.email` | string\|null | no |  |
| `user.fullName` | string\|null | no |  |
| `user.roles` | string[]\|null | no | Product role names. Each becomes a role claim; role grants (PrincipalType.Role) match these strings exactly (case-sensitive). |
| `user.capabilities` | string[]\|null | no | Any of Viewer, Builder, DatasetAdmin, ConnectionAdmin, TenantAdmin (case-insensitive, unknown dropped). NOT hierarchical: none sent = Viewer only; ["Builder"] alone does NOT include Viewer, so GETs fail. Send e.g. ["Viewer","Builder"]. TenantAdmin passes every check. |
| `user.attributes` | map<string,string[]>\|null | no | Row-rule attribute values, e.g. {"branchIds":["3","7"]}. Claim dash_attr:<name>. |
| `parameters` | map<string,string\|null>\|null | no | Dataset query parameter values baked into the token (claim dash_param:<name>). Overridable per call by X-Dashboard-Parameters header. |
| `tenantId` | string\|null | no | Optional product tenant (letters, digits, . _ -). Each gets separate Dashboard data under the licence; licence tenant + ':' + tenantId max 64 chars. |

```json
{
  "clientId": "acme-client",
  "clientSecret": "<secret>",
  "user": {
    "id": "u-17",
    "email": "nimal@acme.com",
    "fullName": "Nimal Perera",
    "roles": [
      "SALES_MANAGER"
    ],
    "capabilities": [
      "Viewer",
      "Builder"
    ],
    "attributes": {
      "branchIds": [
        "3"
      ]
    }
  },
  "parameters": null,
  "tenantId": null
}
```

Response **200**: { token:string (JWT), expiresAt:datetime, warning:string\|null }

```json
{
  "token": "eyJhbGciOi...",
  "expiresAt": "2026-11-19T10:15:00+00:00",
  "warning": null
}
```

Notes: Absolute path /api/v1/embed/token. No Authorization header. Errors: 401 {message:"Invalid client."}, 403 licence expired / MaxUsers reached, 400 {message:"User ID is required."} or invalid tenantId. Token lifetime Dashboard:Embed:TokenMinutes (default 15). Cache per user, renew ~1 min before expiresAt.

### getConfig — `GET /config`

Response **200**: { hostingMode:string, licenceId:string, expiresAt:datetime, inGracePeriod:bool, features:{builder,connectors,mySql,rowSecurity,export,ai,ososDatasets:bool}, limits:DashboardLicenceLimits (e.g. maxUsers, maxDashboards), defaultModule:string\|null, modules:[{code,name,isDefault}] }

```json
{
  "hostingMode": "Shared",
  "licenceId": "LIC-001",
  "expiresAt": "2027-12-31T00:00:00+00:00",
  "inGracePeriod": false,
  "features": {
    "builder": true,
    "connectors": true,
    "mySql": true,
    "rowSecurity": true,
    "export": true,
    "ai": false,
    "ososDatasets": false
  },
  "limits": {
    "maxUsers": 100,
    "maxDashboards": 50
  },
  "defaultModule": "SALES",
  "modules": [
    {
      "code": "SALES",
      "name": "Sales",
      "isDefault": true
    }
  ]
}
```

Notes: 403 {message} when the tenant has no licence. limits fields come from DashboardLicenceLimits (maxUsers, maxDashboards, ...).

### getMyCapabilities — `GET /me/capabilities`

Response **200**: { userId:uuid (Dashboard user id = token sub), callType:string, roles:string[], capabilities:string[] }

```json
{
  "userId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "callType": "External",
  "roles": [
    "SALES_MANAGER"
  ],
  "capabilities": [
    "Viewer",
    "Builder"
  ]
}
```

Notes: userId is the Dashboard GUID of the product user (needed e.g. for data-source User permissions and comparing dashboard.ownerId).

## Modules

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listModules` | GET | `/modules` | Viewer | no | 200 |
| `seedModules` | PUT | `/modules` | TenantAdmin | no | 200 |

### listModules — `GET /modules`

Response **200**: ExternalModuleDto[] { code, name, isDefault, isActive, sortOrder }

```json
[
  {
    "code": "SALES",
    "name": "Sales",
    "isDefault": true,
    "isActive": true,
    "sortOrder": 1
  }
]
```

Notes: A tenant that never seeded gets module DEFAULT.

### seedModules — `PUT /modules`

Body: **ExternalModuleSeed[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].code` | string | yes | Module code, ^[A-Za-z0-9_.-]+$, max 50, unique (case-insensitive) in the list. |
| `[].name` | string | yes | Display name, max 200. |
| `[].isDefault` | bool\|null | no | Default module used when the X-Dashboard-Module header is missing. |
| `[].isActive` | bool\|null | no |  |
| `[].sortOrder` | int\|null | no |  |

```json
[
  {
    "code": "SALES",
    "name": "Sales",
    "isDefault": true,
    "isActive": true,
    "sortOrder": 1
  },
  {
    "code": "HR",
    "name": "Human resources",
    "isDefault": false,
    "isActive": true,
    "sortOrder": 2
  }
]
```

Response **200**: ExternalModuleDto[]

```json
[
  {
    "code": "SALES",
    "name": "Sales",
    "isDefault": true,
    "isActive": true,
    "sortOrder": 1
  },
  {
    "code": "HR",
    "name": "Human resources",
    "isDefault": false,
    "isActive": true,
    "sortOrder": 2
  }
]
```

Notes: Upsert by code; modules missing from the list are deactivated. Non-empty list required.

## DataSources

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listDataSourceTypes` | GET | `/data-sources/types` | DatasetAdmin | yes | 200 |
| `listDataSources` | GET | `/data-sources` | DatasetAdmin | yes | 200 |
| `getDataSource` | GET | `/data-sources/{id}` | DatasetAdmin | yes | 200 |
| `createDataSource` | POST | `/data-sources` | ConnectionAdmin | yes | 200 |
| `updateDataSource` | PUT | `/data-sources/{id}` | ConnectionAdmin | yes | 200 |
| `deleteDataSource` | DELETE | `/data-sources/{id}` | ConnectionAdmin | yes | 204 |
| `testDataSourceSettings` | POST | `/data-sources/test` | ConnectionAdmin | yes | 200 |
| `testDataSource` | POST | `/data-sources/{id}/test` | ConnectionAdmin | yes | 200 |
| `listDataSourceObjects` | GET | `/data-sources/{id}/objects` | DatasetAdmin | yes | 200 |
| `listDataSourceColumns` | GET | `/data-sources/{id}/columns` | DatasetAdmin | yes | 200 |
| `listDataSourceRelationships` | GET | `/data-sources/{id}/relationships` | DatasetAdmin | yes | 200 |
| `previewDataSourceObject` | POST | `/data-sources/{id}/preview` | DatasetAdmin | yes | 200 |
| `getDataSourcePermissions` | GET | `/data-sources/{id}/permissions` | DatasetAdmin | yes | 200 |
| `saveDataSourcePermissions` | PUT | `/data-sources/{id}/permissions` | ConnectionAdmin | yes | 204 |
| `renderQueryDesign` | POST | `/data-source-queries/{id}/design/render` | DatasetAdmin | yes | 200 |
| `validateQueryFormula` | POST | `/data-source-queries/{id}/design/validate-formula` | DatasetAdmin | yes | 200 |
| `previewDataSourceQuery` | POST | `/data-source-queries/{id}/preview` | DatasetAdmin | yes | 200 |
| `describeDataSourceQuery` | POST | `/data-source-queries/{id}/describe` | DatasetAdmin | yes | 200 |

### listDataSourceTypes — `GET /data-sources/types`

Response **200**: DataSourceTypeDto[] { type:int\|null, name, category, available:bool, defaultPort:int\|null }

```json
[
  {
    "type": 0,
    "name": "PostgreSQL",
    "category": "Database",
    "available": true,
    "defaultPort": 5432
  }
]
```

### listDataSources — `GET /data-sources`

Response **200**: DataSourceSummaryDto[] { id, name, type:int, host, database, status:int, lastTestedAt, usageCount, isOwner }

```json
[
  {
    "id": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
    "name": "Sales DB",
    "type": 0,
    "host": "db.acme.local",
    "database": "sales",
    "status": 1,
    "lastTestedAt": "2026-11-19T08:00:00+00:00",
    "usageCount": 1,
    "isOwner": true
  }
]
```

Notes: Plain array (no paging).

### getDataSource — `GET /data-sources/{id}`

Route: `id` (uuid)

Response **200**: DataSourceDetailDto { id, name, type, host, port, database, username, sslMode, commandTimeoutSeconds, rowLimit, hasPassword, status, lastTestedAt, lastTestMessage, serverVersion, usageCount, isOwner }

```json
{
  "id": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000,
  "hasPassword": true,
  "status": 1,
  "lastTestedAt": "2026-11-19T08:00:00+00:00",
  "lastTestMessage": "Connected",
  "serverVersion": "PostgreSQL 16.2",
  "usageCount": 1,
  "isOwner": true
}
```

Notes: Password never returned.

### createDataSource — `POST /data-sources`

Body: **SaveDataSourceDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `name` | string | yes | Unique per tenant, NotEmpty. |
| `type` | enum ConnectorType (int) | yes |  PostgreSql=0, SqlServer=1, MySql=2 |
| `host` | string | yes | NotEmpty. |
| `port` | int\|null | no | 1..65535; null = connector default port. |
| `database` | string | yes | NotEmpty. |
| `username` | string | yes | NotEmpty. |
| `password` | string\|null | no | Empty/null on update or test keeps the saved password. |
| `sslMode` | enum DataSourceSslMode (int) | no | Default Preferred (0). Preferred=0, Required=1, Disabled=2 |
| `commandTimeoutSeconds` | int | no | Default 300 (5..1800). |
| `rowLimit` | int | no | Default 100000 (1..1000000). |
| `id` | uuid\|null | no | Ignored on create; id comes from the route on update. |

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": "s3cret",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response **200**: uuid (JSON string)

```json
"6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6"
```

Notes: Returns 200 (not 201). MySQL needs licence feature MySql. Name must be unique.

### updateDataSource — `PUT /data-sources/{id}`

Route: `id` (uuid)

Body: **SaveDataSourceDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `name` | string | yes | Unique per tenant, NotEmpty. |
| `type` | enum ConnectorType (int) | yes |  PostgreSql=0, SqlServer=1, MySql=2 |
| `host` | string | yes | NotEmpty. |
| `port` | int\|null | no | 1..65535; null = connector default port. |
| `database` | string | yes | NotEmpty. |
| `username` | string | yes | NotEmpty. |
| `password` | string\|null | no | Empty/null on update or test keeps the saved password. |
| `sslMode` | enum DataSourceSslMode (int) | no | Default Preferred (0). Preferred=0, Required=1, Disabled=2 |
| `commandTimeoutSeconds` | int | no | Default 300 (5..1800). |
| `rowLimit` | int | no | Default 100000 (1..1000000). |
| `id` | uuid\|null | no | Ignored on create; id comes from the route on update. |

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": null,
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response **200**: uuid

```json
"6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6"
```

Notes: Owner only. Null/empty password keeps the saved one.

### deleteDataSource — `DELETE /data-sources/{id}`

Route: `id` (uuid)

Response **204**: empty

Notes: Owner only.

### testDataSourceSettings — `POST /data-sources/test`

Body: **SaveDataSourceDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `name` | string | yes | Unique per tenant, NotEmpty. |
| `type` | enum ConnectorType (int) | yes |  PostgreSql=0, SqlServer=1, MySql=2 |
| `host` | string | yes | NotEmpty. |
| `port` | int\|null | no | 1..65535; null = connector default port. |
| `database` | string | yes | NotEmpty. |
| `username` | string | yes | NotEmpty. |
| `password` | string\|null | no | Empty/null on update or test keeps the saved password. |
| `sslMode` | enum DataSourceSslMode (int) | no | Default Preferred (0). Preferred=0, Required=1, Disabled=2 |
| `commandTimeoutSeconds` | int | no | Default 300 (5..1800). |
| `rowLimit` | int | no | Default 100000 (1..1000000). |
| `id` | uuid\|null | no | Ignored on create; id comes from the route on update. |

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": "s3cret",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response **200**: DataSourceTestResultDto { success:bool, message:string, serverVersion:string\|null, elapsedMs:long }

```json
{
  "success": true,
  "message": "Connected",
  "serverVersion": "PostgreSQL 16.2",
  "elapsedMs": 120
}
```

Notes: Tests unsaved settings. With id set and empty password, the saved password is used.

### testDataSource — `POST /data-sources/{id}/test`

Route: `id` (uuid)

Response **200**: DataSourceTestResultDto

```json
{
  "success": true,
  "message": "Connected",
  "serverVersion": "PostgreSQL 16.2",
  "elapsedMs": 98
}
```

Notes: No body. Updates status/lastTestedAt.

### listDataSourceObjects — `GET /data-sources/{id}/objects`

Route: `id` (uuid)

Response **200**: DataSourceObjectDto[] { schema, name, kind }

```json
[
  {
    "schema": "public",
    "name": "orders",
    "kind": "Table"
  }
]
```

Notes: Schema browser: tables and views.

### listDataSourceColumns — `GET /data-sources/{id}/columns`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `schema` | string | no |  |
| `name` | string | yes | Table/view name (REQUIRED, 400 if missing). |

Response **200**: DataSourceColumnDto[] { name, dataType, isPrimaryKey, isNullable }

```json
[
  {
    "name": "amount",
    "dataType": "numeric",
    "isPrimaryKey": false,
    "isNullable": true
  }
]
```

### listDataSourceRelationships — `GET /data-sources/{id}/relationships`

Route: `id` (uuid)

Response **200**: DataSourceRelationshipDto[] { fromSchema, fromTable, fromColumn, toSchema, toTable, toColumn }

```json
[
  {
    "fromSchema": "public",
    "fromTable": "orders",
    "fromColumn": "customer_id",
    "toSchema": "public",
    "toTable": "customers",
    "toColumn": "id"
  }
]
```

### previewDataSourceObject — `POST /data-sources/{id}/preview`

Route: `id` (uuid)

Body: **DataSourcePreviewRequestDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `schema` | string\|null | no |  |
| `name` | string | yes | Table or view name. |

```json
{
  "schema": "public",
  "name": "orders"
}
```

Response **200**: DataSourcePreviewDto { columns:[{name,dataType}], rows:object[] }

```json
{
  "columns": [
    {
      "name": "amount",
      "dataType": "numeric"
    }
  ],
  "rows": [
    {
      "amount": 120.5
    }
  ]
}
```

Notes: Read POST (first rows of a table).

### getDataSourcePermissions — `GET /data-sources/{id}/permissions`

Route: `id` (uuid)

Response **200**: DataSourcePermissionDto[] { principalType:int, principalId:string }

```json
[
  {
    "principalType": 1,
    "principalId": "SALES_MANAGER"
  }
]
```

Notes: User principalIds are Dashboard user GUIDs (not mapped).

### saveDataSourcePermissions — `PUT /data-sources/{id}/permissions`

Route: `id` (uuid)

Body: **DataSourcePermissionDto[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].principalType` | enum DataSourcePrincipalType (int) | yes |  User=0, Role=1 |
| `[].principalId` | string | yes | Role: product role name. User: the Dashboard user GUID (NOT the product user id — data-source permissions are not mapped). Max 100. |

```json
[
  {
    "principalType": 1,
    "principalId": "SALES_MANAGER"
  }
]
```

Response **204**: empty

Notes: Replaces the list. Who (besides the creator) may USE the data source for datasets.

### renderQueryDesign — `POST /data-source-queries/{id}/design/render`

Route: `id` (uuid)

Body: **RenderQueryDesignRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `design` | json object | yes | Query-builder design JSON (same JSON stored in dataset.queryDesignJson). |

```json
{
  "design": {
    "...": "query-builder design JSON"
  }
}
```

Response **200**: { sql:string, errors:string[] }

```json
{
  "sql": "SELECT ...",
  "errors": []
}
```

Notes: {id} = data source id.

### validateQueryFormula — `POST /data-source-queries/{id}/design/validate-formula`

Route: `id` (uuid)

Body: **ValidateFormulaRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `design` | json object | yes | Query-builder design JSON. |
| `expression` | string | yes | Formula expression. |
| `resultType` | string\|null | no |  |

```json
{
  "design": {
    "...": "design JSON"
  },
  "expression": "[amount] * 1.15",
  "resultType": "Number"
}
```

Response **200**: { valid:bool, message:string\|null, sql:string\|null }

```json
{
  "valid": true,
  "message": null,
  "sql": "\"amount\" * 1.15"
}
```

### previewDataSourceQuery — `POST /data-source-queries/{id}/preview`

Route: `id` (uuid)

Body: **DataSourceQueryRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `sqlQuery` | string\|null | no | Written SQL (one of sqlQuery / design). |
| `design` | json object\|null | no | Query-builder design JSON. |
| `parameters` | QueryParameterValue[]\|null | no | [{name:string, value:string\|null}] values for @parameters in the SQL. |

```json
{
  "sqlQuery": "SELECT region, SUM(amount) AS amount FROM orders GROUP BY region",
  "design": null,
  "parameters": []
}
```

Response **200**: { columns:[{name, clrType, fieldType}], rows:object[], sql:string }

```json
{
  "columns": [
    {
      "name": "region",
      "clrType": "String",
      "fieldType": "String"
    }
  ],
  "rows": [
    {
      "region": "GCC",
      "amount": 1000
    }
  ],
  "sql": "SELECT ..."
}
```

Notes: Query preview before saving a dataset.

### describeDataSourceQuery — `POST /data-source-queries/{id}/describe`

Route: `id` (uuid)

Body: **DataSourceQueryRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `sqlQuery` | string\|null | no | Written SQL (one of sqlQuery / design). |
| `design` | json object\|null | no | Query-builder design JSON. |
| `parameters` | QueryParameterValue[]\|null | no | [{name:string, value:string\|null}] values for @parameters in the SQL. |

```json
{
  "sqlQuery": "SELECT region, amount FROM orders",
  "design": null,
  "parameters": []
}
```

Response **200**: { columns:[{name, clrType, fieldType}], sql:string }

```json
{
  "columns": [
    {
      "name": "region",
      "clrType": "String",
      "fieldType": "String"
    }
  ],
  "sql": "SELECT ..."
}
```

Notes: Columns only (use to build dataset fields).

## Datasets

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listDatasets` | GET | `/dashboard-datasets` | Viewer | yes | 200 |
| `getDataset` | GET | `/dashboard-datasets/{id}` | Viewer | yes | 200 |
| `createDataset` | POST | `/dashboard-datasets` | DatasetAdmin | yes | 201 |
| `updateDataset` | PUT | `/dashboard-datasets/{id}` | DatasetAdmin | yes | 200 |
| `deleteDataset` | DELETE | `/dashboard-datasets/{id}` | DatasetAdmin | yes | 200 |
| `detectDatasetFields` | GET | `/dashboard-datasets/{id}/detect-fields` | Viewer | yes | 200 |
| `addDatasetField` | POST | `/dashboard-datasets/{id}/fields` | DatasetAdmin | yes | 201 |
| `updateDatasetField` | PUT | `/dashboard-datasets/fields/{fieldId}` | DatasetAdmin | yes | 200 |
| `deleteDatasetField` | DELETE | `/dashboard-datasets/fields/{fieldId}` | DatasetAdmin | yes | 200 |
| `saveDatasetParameters` | PUT | `/dashboard-datasets/{id}/parameters` | DatasetAdmin | yes | 200 |
| `getDatasetDropdownValues` | GET | `/dashboard-datasets/{id}/dropdown-values` | Viewer | yes | 200 |
| `getDatasetDropdownOptions` | GET | `/dashboard-datasets/{id}/dropdown-options` | Viewer | yes | 200 |
| `saveNewDataset` | POST | `/dashboard-datasets/save` | DatasetAdmin | yes | 200 |
| `saveExistingDataset` | PUT | `/dashboard-datasets/save` | DatasetAdmin | yes | 200 |
| `previewDatasetAs` | POST | `/dashboard-datasets/{id}/preview-as` | DatasetAdmin | yes | 200 |

### listDatasets — `GET /dashboard-datasets`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:DatasetDefinition entity {id, code, name, description, moduleScope, dataSourceType, sourceDatasetId, connectionString, dbProvider, sqlQuery, dataSourceId, queryDesignJson, isActive, isDeleted, status, isSystemSeed, fieldsCount, fields, parameters, createdDate, updatedDate,...}[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

Notes: Only datasets the caller created or holds a grant on (user or role). Filtered by module (moduleScope = module, ALL or null).

### getDataset — `GET /dashboard-datasets/{id}`

Route: `id` (uuid)

Response **200**: DatasetDefinitionDetailDto { id, code, name, description, moduleScope, dataSourceType, sourceDatasetId, connectionString, sqlQuery, isActive, fields:DatasetFieldDto[], parameters:[{id,parameterName,displayName,defaultValue,isRequired}], status, createdDate, createdBy, updatedDate, updatedBy, dbProvider, dataSourceId, queryDesignJson }

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

Notes: Needs dataset Use. Hidden columns removed from fields.

### createDataset — `POST /dashboard-datasets`

Body: **CreateDatasetDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `code` | string | yes | Dataset code. |
| `name` | string | yes | NotEmpty, max 200. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null (= every module). |
| `dataSourceType` | enum DataSourceType (int) | yes | Embed: must be DirectSql (1). OwnDataset (0) or sourceDatasetId is refused. OwnDataset=0, DirectSql=1, ApiEndpoint=2, CustomFile=3 |
| `sourceDatasetId` | uuid\|null | no | Embed: must be null. |
| `connectionString` | string\|null | no | Ignored when dataSourceId is set (Connectors on = dataSourceId required). |
| `sqlQuery` | string\|null | no | SELECT used by the dataset (or use queryDesignJson). |
| `status` | enum Status (int) | yes | Normally 0 (Active). Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `dbProvider` | enum DatasetDbProvider (int) | no | Only with DirectSql; ignored when dataSourceId is set. PostgreSQL=0, SqlServer=1, MySql=2 |
| `dataSourceId` | uuid\|null | no | Saved data source (Connectors). Required for DirectSql when Connectors are on (always in Dashboard.Web). |
| `queryDesignJson` | string\|null | no | Query-builder design as a JSON STRING. |

```json
{
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", amount AS \"Amount\" FROM orders",
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

Response **201**: uuid (JSON string); Location header

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

Notes: Header only (no fields). Prefer saveNewDataset (fields in one call). Creator owns the dataset.

### updateDataset — `PUT /dashboard-datasets/{id}`

Route: `id` (uuid)

Body: **UpdateDatasetDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes | Overwritten with the route id. |
| `code` | string | yes | Dataset code. |
| `name` | string | yes | NotEmpty, max 200. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null (= every module). |
| `dataSourceType` | enum DataSourceType (int) | yes | Embed: must be DirectSql (1). OwnDataset (0) or sourceDatasetId is refused. OwnDataset=0, DirectSql=1, ApiEndpoint=2, CustomFile=3 |
| `sourceDatasetId` | uuid\|null | no | Embed: must be null. |
| `connectionString` | string\|null | no | Ignored when dataSourceId is set (Connectors on = dataSourceId required). |
| `sqlQuery` | string\|null | no | SELECT used by the dataset (or use queryDesignJson). |
| `isActive` | bool | yes |  |
| `status` | enum Status (int) | yes | Normally 0 (Active). Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `dbProvider` | enum DatasetDbProvider (int) | no | Only with DirectSql; ignored when dataSourceId is set. PostgreSQL=0, SqlServer=1, MySql=2 |
| `dataSourceId` | uuid\|null | no | Saved data source (Connectors). Required for DirectSql when Connectors are on (always in Dashboard.Web). |
| `queryDesignJson` | string\|null | no | Query-builder design as a JSON STRING. |

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", amount AS \"Amount\" FROM orders",
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null,
  "isActive": true
}
```

Response **200**: uuid

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

Notes: Needs dataset Manage.

### deleteDataset — `DELETE /dashboard-datasets/{id}`

Route: `id` (uuid)

Response **200**: bool

```json
true
```

Notes: Needs Manage.

### detectDatasetFields — `GET /dashboard-datasets/{id}/detect-fields`

Route: `id` (uuid)

Response **200**: DatasetFieldDto[]

```json
[
  {
    "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "fieldName": "Region",
    "displayName": "Region",
    "dataType": 0,
    "usageType": 1,
    "allowForXAxis": true,
    "allowForYAxis": false,
    "allowForZAxis": false,
    "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
    "description": null,
    "isCommonFilter": false,
    "commonFilterName": null,
    "filterBehavior": null,
    "dropdownDatasetId": null,
    "dropdownSqlQuery": null
  }
]
```

Notes: Runs the dataset SQL to propose fields. Handler needs dataset Manage (capability check is Viewer since GET).

### addDatasetField — `POST /dashboard-datasets/{id}/fields`

Route: `id` (uuid)

Body: **AddDatasetFieldDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `datasetDefinitionId` | uuid | no | Overwritten with route {id}. |
| `fieldName` | string | yes |  |
| `displayName` | string | yes |  |
| `dataType` | enum FieldDataType (int) | yes |  String=0, Number=1, Boolean=2, DateTime=3, Date=4, Json=5, Guid=6 |
| `usageType` | enum FieldUsageType (int) | yes |  Metric=0, Dimension=1, Both=2 |
| `allowForXAxis` | bool | yes |  |
| `allowForYAxis` | bool | yes |  |
| `allowForZAxis` | bool | yes |  |
| `allowedOperatorsJson` | string | yes | JSON array as a STRING, e.g. "[\"=\",\"in\"]". |
| `description` | string\|null | no |  |
| `isCommonFilter` | bool | yes |  |
| `commonFilterName` | string\|null | no |  |
| `filterBehavior` | string\|null | no |  |
| `dropdownDatasetId` | uuid\|null | no |  |
| `dropdownSqlQuery` | string\|null | no | Custom dropdown SQL (blocked for users with a row rule). |

```json
{
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "fieldName": "Country",
  "displayName": "Country",
  "dataType": 0,
  "usageType": 1,
  "allowForXAxis": true,
  "allowForYAxis": false,
  "allowForZAxis": false,
  "allowedOperatorsJson": "[\"=\",\"in\"]",
  "description": null,
  "isCommonFilter": false,
  "commonFilterName": null,
  "filterBehavior": null,
  "dropdownDatasetId": null,
  "dropdownSqlQuery": null
}
```

Response **201**: uuid (field id)

```json
"8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d"
```

Notes: Needs Manage. dataType/usageType here are INT enums (unlike saveDataset where they are strings).

### updateDatasetField — `PUT /dashboard-datasets/fields/{fieldId}`

Route: `fieldId` (uuid)

Body: **UpdateDatasetFieldDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `fieldId` | uuid | no | Overwritten with route {fieldId}. |
| `fieldName` | string | yes |  |
| `displayName` | string | yes |  |
| `dataType` | enum FieldDataType (int) | yes |  String=0, Number=1, Boolean=2, DateTime=3, Date=4, Json=5, Guid=6 |
| `usageType` | enum FieldUsageType (int) | yes |  Metric=0, Dimension=1, Both=2 |
| `allowForXAxis` | bool | yes |  |
| `allowForYAxis` | bool | yes |  |
| `allowForZAxis` | bool | yes |  |
| `allowedOperatorsJson` | string | yes | JSON array as a STRING, e.g. "[\"=\",\"in\"]". |
| `description` | string\|null | no |  |
| `isCommonFilter` | bool | yes |  |
| `commonFilterName` | string\|null | no |  |
| `filterBehavior` | string\|null | no |  |
| `dropdownDatasetId` | uuid\|null | no |  |
| `dropdownSqlQuery` | string\|null | no | Custom dropdown SQL (blocked for users with a row rule). |

```json
{
  "fieldId": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
  "fieldName": "Region",
  "displayName": "Sales region",
  "dataType": 0,
  "usageType": 1,
  "allowForXAxis": true,
  "allowForYAxis": false,
  "allowForZAxis": false,
  "allowedOperatorsJson": "[\"=\",\"in\"]",
  "description": null,
  "isCommonFilter": false,
  "commonFilterName": null,
  "filterBehavior": null,
  "dropdownDatasetId": null,
  "dropdownSqlQuery": null
}
```

Response **200**: uuid

```json
"8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d"
```

Notes: Needs Manage on the field's dataset.

### deleteDatasetField — `DELETE /dashboard-datasets/fields/{fieldId}`

Route: `fieldId` (uuid)

Response **200**: bool

```json
true
```

### saveDatasetParameters — `PUT /dashboard-datasets/{id}/parameters`

Route: `id` (uuid)

Body: **DatasetParameterDto[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].parameterName` | string | yes |  |
| `[].displayName` | string | yes |  |
| `[].defaultValue` | string | yes |  |
| `[].isRequired` | bool | yes |  |

```json
[
  {
    "parameterName": "fromDate",
    "displayName": "From date",
    "defaultValue": "2026-01-01",
    "isRequired": false
  }
]
```

Response **200**: bool

```json
true
```

Notes: Replaces parameters. Values at runtime: token parameters / X-Dashboard-Parameters header.

### getDatasetDropdownValues — `GET /dashboard-datasets/{id}/dropdown-values`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `valueField` | string | no |  |
| `labelField` | string | no |  |

Response **200**: DropdownOptionDto[] { value, label }

```json
[
  {
    "value": "GCC",
    "label": "GCC"
  }
]
```

Notes: All distinct values (unpaged). Needs Use.

### getDatasetDropdownOptions — `GET /dashboard-datasets/{id}/dropdown-options`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `valueField` | string | no |  |
| `labelField` | string | no |  |
| `search` | string | no |  |
| `skip` | int | no |  |
| `take` | int | no |  |
| `values` | string[] | no | Repeat the key: values=a&values=b (resolve labels of selected values). |

Response **200**: DropdownOptionsPageDto { items:[{value,label}], hasMore:bool }

```json
{
  "items": [
    {
      "value": "GCC",
      "label": "GCC"
    }
  ],
  "hasMore": false
}
```

Notes: Paged distinct values.

### saveNewDataset — `POST /dashboard-datasets/save`

Body: **SaveDatasetDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid\|null | no | null/omitted on POST (new); the dataset id on PUT (edit). |
| `code` | string | yes | Dataset code. |
| `name` | string | yes | NotEmpty, max 200. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null (= every module). |
| `dataSourceType` | enum DataSourceType (int) | yes | Embed: must be DirectSql (1). OwnDataset (0) or sourceDatasetId is refused. OwnDataset=0, DirectSql=1, ApiEndpoint=2, CustomFile=3 |
| `sourceDatasetId` | uuid\|null | no | Embed: must be null. |
| `connectionString` | string\|null | no | Ignored when dataSourceId is set (Connectors on = dataSourceId required). |
| `sqlQuery` | string\|null | no | SELECT used by the dataset (or use queryDesignJson). |
| `isActive` | bool | yes |  |
| `fields` | SaveDatasetFieldDto[] | yes | Full field list (replaces). |
| `fields[].id` | uuid\|null | no | Existing field id or null. |
| `fields[].fieldName` | string | yes | Column name, max 150. |
| `fields[].displayName` | string | yes | Max 150. |
| `fields[].dataType` | string | yes | STRING (not int): "String"\|"Number"\|"Boolean"\|"DateTime"\|"Date"\|"JSON"\|"Guid" (anything else = String). |
| `fields[].usageType` | string | yes | STRING: "Metric"\|"Dimension"\|"Both" (anything else = Dimension). |
| `fields[].xAxis` | bool | yes |  |
| `fields[].yAxis` | bool | yes |  |
| `fields[].zAxis` | bool | yes |  |
| `fields[].allowedOperators` | string[] | yes | e.g. ["=","!=","in",">","<"]. |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `dbProvider` | enum DatasetDbProvider (int) | no |  PostgreSQL=0, SqlServer=1, MySql=2 |
| `dataSourceId` | uuid\|null | no | Required for DirectSql in Dashboard.Web. |
| `queryDesignJson` | string\|null | no | JSON string. |
| `parameters` | DatasetParameterDto[]\|null | no | Query parameters: [{parameterName, displayName, defaultValue, isRequired}] (names unique, valid identifiers, not reserved). |

```json
{
  "id": null,
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": "Order lines",
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", order_date AS \"OrderDate\", amount AS \"Amount\" FROM orders",
  "isActive": true,
  "fields": [
    {
      "id": null,
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": "String",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": [
        "=",
        "!=",
        "in"
      ]
    },
    {
      "id": null,
      "fieldName": "OrderDate",
      "displayName": "Order date",
      "dataType": "Date",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": [
        "=",
        ">=",
        "<="
      ]
    },
    {
      "id": null,
      "fieldName": "Amount",
      "displayName": "Amount",
      "dataType": "Number",
      "usageType": "Metric",
      "xAxis": false,
      "yAxis": true,
      "zAxis": false,
      "allowedOperators": [
        "=",
        ">",
        "<"
      ]
    }
  ],
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null,
  "parameters": []
}
```

Response **200**: uuid

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

Notes: Header + fields + parameters in one call (what the FE form uses). Returns 200.

### saveExistingDataset — `PUT /dashboard-datasets/save`

Body: **SaveDatasetDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid\|null | no | null/omitted on POST (new); the dataset id on PUT (edit). |
| `code` | string | yes | Dataset code. |
| `name` | string | yes | NotEmpty, max 200. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null (= every module). |
| `dataSourceType` | enum DataSourceType (int) | yes | Embed: must be DirectSql (1). OwnDataset (0) or sourceDatasetId is refused. OwnDataset=0, DirectSql=1, ApiEndpoint=2, CustomFile=3 |
| `sourceDatasetId` | uuid\|null | no | Embed: must be null. |
| `connectionString` | string\|null | no | Ignored when dataSourceId is set (Connectors on = dataSourceId required). |
| `sqlQuery` | string\|null | no | SELECT used by the dataset (or use queryDesignJson). |
| `isActive` | bool | yes |  |
| `fields` | SaveDatasetFieldDto[] | yes | Full field list (replaces). |
| `fields[].id` | uuid\|null | no | Existing field id or null. |
| `fields[].fieldName` | string | yes | Column name, max 150. |
| `fields[].displayName` | string | yes | Max 150. |
| `fields[].dataType` | string | yes | STRING (not int): "String"\|"Number"\|"Boolean"\|"DateTime"\|"Date"\|"JSON"\|"Guid" (anything else = String). |
| `fields[].usageType` | string | yes | STRING: "Metric"\|"Dimension"\|"Both" (anything else = Dimension). |
| `fields[].xAxis` | bool | yes |  |
| `fields[].yAxis` | bool | yes |  |
| `fields[].zAxis` | bool | yes |  |
| `fields[].allowedOperators` | string[] | yes | e.g. ["=","!=","in",">","<"]. |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `dbProvider` | enum DatasetDbProvider (int) | no |  PostgreSQL=0, SqlServer=1, MySql=2 |
| `dataSourceId` | uuid\|null | no | Required for DirectSql in Dashboard.Web. |
| `queryDesignJson` | string\|null | no | JSON string. |
| `parameters` | DatasetParameterDto[]\|null | no | Query parameters: [{parameterName, displayName, defaultValue, isRequired}] (names unique, valid identifiers, not reserved). |

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": "Order lines",
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", order_date AS \"OrderDate\", amount AS \"Amount\" FROM orders",
  "isActive": true,
  "fields": [
    {
      "id": null,
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": "String",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": [
        "=",
        "!=",
        "in"
      ]
    },
    {
      "id": null,
      "fieldName": "OrderDate",
      "displayName": "Order date",
      "dataType": "Date",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": [
        "=",
        ">=",
        "<="
      ]
    },
    {
      "id": null,
      "fieldName": "Amount",
      "displayName": "Amount",
      "dataType": "Number",
      "usageType": "Metric",
      "xAxis": false,
      "yAxis": true,
      "zAxis": false,
      "allowedOperators": [
        "=",
        ">",
        "<"
      ]
    }
  ],
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null,
  "parameters": []
}
```

Response **200**: uuid

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

Notes: Same handler as POST; id in body selects the dataset (needs Manage). Fails if widgets use the dataset ("cannot be edited").

### previewDatasetAs — `POST /dashboard-datasets/{id}/preview-as`

Route: `id` (uuid)

Body: **PreviewDatasetAsRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `principal` | PreviewPrincipalDto | yes | Who to preview as. |
| `principal.roles` | string[]\|null | no | Product role names. |
| `principal.userId` | string\|null | no | Product user id. |
| `principal.attributes` | map<string,string[]>\|null | no | Row-rule attributes. |
| `limit` | int\|null | no | Rows, default 20, max 100. |

```json
{
  "principal": {
    "roles": [
      "SALES_REP"
    ],
    "userId": "u-42",
    "attributes": {
      "branchIds": [
        "3"
      ]
    }
  },
  "limit": 20
}
```

Response **200**: DatasetPreviewAsDto { canUse, canManage, rowRuleColumn, rowRuleValues:string[], hiddenColumns:string[], columns:string[], rows:object[], error:string\|null }

```json
{
  "canUse": true,
  "canManage": false,
  "rowRuleColumn": "BranchId",
  "rowRuleValues": [
    "3"
  ],
  "hiddenColumns": [
    "Cost"
  ],
  "columns": [
    "Region",
    "Amount"
  ],
  "rows": [
    {
      "Region": "GCC",
      "Amount": 100
    }
  ],
  "error": null
}
```

Notes: Embed only. Needs Manage. Shows what another user would see (grants, row rule, hidden columns).

## Filters

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listFilters` | GET | `/dashboard-filters` | Viewer | yes | 200 |
| `getFilter` | GET | `/dashboard-filters/{id}` | Viewer | yes | 200 |
| `createFilter` | POST | `/dashboard-filters` | Builder | yes | 201 |
| `updateFilter` | PUT | `/dashboard-filters/{id}` | Builder | yes | 200 |
| `deleteFilter` | DELETE | `/dashboard-filters/{id}` | Builder | yes | 200 |
| `getFilterDropdownValues` | GET | `/dashboard-filters/{id}/dropdown-values` | Viewer | yes | 200 |
| `getFilterDropdownOptions` | GET | `/dashboard-filters/{id}/dropdown-options` | Viewer | yes | 200 |

### listFilters — `GET /dashboard-filters`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `moduleScope` | string | no |  |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:DashboardFilterDefinition entity {id, code, name, displayName, description, moduleScope, valueType, filterBehavior, default*, dropdownDatasetId, dropdownSqlQuery, dropdownValueField, dropdownLabelField, dateDefaultMode, ..., isActive, isDeleted, status}[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
      "code": "REGION",
      "name": "Region",
      "displayName": "Region",
      "description": null,
      "moduleScope": "SALES",
      "valueType": 4,
      "filterBehavior": "multiselect",
      "defaultStringValue": null,
      "defaultNumberValue": null,
      "defaultBoolValue": null,
      "defaultDropdownValue": null,
      "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "dropdownSqlQuery": null,
      "dateDefaultMode": 0,
      "dateRelativePreset": null,
      "dateOffsetExpression": null,
      "dateCustomFrom": null,
      "dateCustomTo": null,
      "status": 0,
      "renderMode": null,
      "quickPresetsJson": null,
      "defaultPreset": null,
      "dateCustomFromAnchor": null,
      "dateCustomToAnchor": null,
      "dropdownValueField": "Region",
      "dropdownLabelField": "Region",
      "isActive": true,
      "isDeleted": false
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getFilter — `GET /dashboard-filters/{id}`

Route: `id` (uuid)

Response **200**: DashboardFilterDefinitionDto (create fields + id, isActive, createdDate, createdBy, updatedDate, updatedBy)

```json
{
  "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region",
  "isActive": true,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
}
```

### createFilter — `POST /dashboard-filters`

Body: **CreateDashboardFilterDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `code` | string | yes |  |
| `name` | string | yes | Linking key (matched to dataset field / widget filter mapping), max 100. |
| `displayName` | string | yes | UI label, max 150. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null. |
| `valueType` | enum FilterValueType (int) | yes |  String=0, Number=1, Boolean=2, Period=3, Dropdown=4 |
| `filterBehavior` | string\|null | no | Free string used by the UI, e.g. "multiselect". |
| `defaultStringValue` | string\|null | no |  |
| `defaultNumberValue` | double\|null | no |  |
| `defaultBoolValue` | bool\|null | no |  |
| `defaultDropdownValue` | string\|null | no |  |
| `dropdownDatasetId` | uuid\|null | no | Dashboard dataset providing dropdown values (embed: required for Dropdown filters). |
| `dropdownSqlQuery` | string\|null | no |  |
| `dateDefaultMode` | enum DateDefaultMode (int) | yes |  None=0, Today=1, RelativeRange=2, Offset=3, CustomFixed=4 |
| `dateRelativePreset` | string\|null | no | Required when dateDefaultMode=RelativeRange: today\|yesterday\|this_week\|last_7_days\|last_30_days\|this_month\|mtd\|last_month\|last_3_months\|last_6_months\|last_12_months\|this_quarter\|qtd\|last_quarter\|this_year\|last_year\|ytd |
| `dateOffsetExpression` | string\|null | no | e.g. Add(-7d) |
| `dateCustomFrom` | datetime\|null | no |  |
| `dateCustomTo` | datetime\|null | no |  |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `renderMode` | string\|null | no | Period filters: required, "buttons"\|"picker"\|"both". |
| `quickPresetsJson` | string\|null | no | Period button presets as JSON string (required, non-empty when renderMode shows buttons). |
| `defaultPreset` | string\|null | no |  |
| `dateCustomFromAnchor` | string\|null | no |  |
| `dateCustomToAnchor` | string\|null | no |  |
| `dropdownValueField` | string\|null | no | Dataset field used as option value. |
| `dropdownLabelField` | string\|null | no | Dataset field used as option label. |

```json
{
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region"
}
```

Response **201**: uuid; Location header

```json
"4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
```

Notes: Capability rule: /dashboard-filters writes are not in the DatasetAdmin list, so Builder (README says DatasetAdmin — see ambiguities).

### updateFilter — `PUT /dashboard-filters/{id}`

Route: `id` (uuid)

Body: **UpdateDashboardFilterDefinitionDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | no | Overwritten with route id. |
| `code` | string | yes |  |
| `name` | string | yes | Linking key (matched to dataset field / widget filter mapping), max 100. |
| `displayName` | string | yes | UI label, max 150. |
| `description` | string\|null | no |  |
| `moduleScope` | string\|null | no | Module code, "ALL" or null. |
| `valueType` | enum FilterValueType (int) | yes |  String=0, Number=1, Boolean=2, Period=3, Dropdown=4 |
| `filterBehavior` | string\|null | no | Free string used by the UI, e.g. "multiselect". |
| `defaultStringValue` | string\|null | no |  |
| `defaultNumberValue` | double\|null | no |  |
| `defaultBoolValue` | bool\|null | no |  |
| `defaultDropdownValue` | string\|null | no |  |
| `dropdownDatasetId` | uuid\|null | no | Dashboard dataset providing dropdown values (embed: required for Dropdown filters). |
| `dropdownSqlQuery` | string\|null | no |  |
| `dateDefaultMode` | enum DateDefaultMode (int) | yes |  None=0, Today=1, RelativeRange=2, Offset=3, CustomFixed=4 |
| `dateRelativePreset` | string\|null | no | Required when dateDefaultMode=RelativeRange: today\|yesterday\|this_week\|last_7_days\|last_30_days\|this_month\|mtd\|last_month\|last_3_months\|last_6_months\|last_12_months\|this_quarter\|qtd\|last_quarter\|this_year\|last_year\|ytd |
| `dateOffsetExpression` | string\|null | no | e.g. Add(-7d) |
| `dateCustomFrom` | datetime\|null | no |  |
| `dateCustomTo` | datetime\|null | no |  |
| `isActive` | bool | yes |  |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `renderMode` | string\|null | no | Period filters: required, "buttons"\|"picker"\|"both". |
| `quickPresetsJson` | string\|null | no | Period button presets as JSON string (required, non-empty when renderMode shows buttons). |
| `defaultPreset` | string\|null | no |  |
| `dateCustomFromAnchor` | string\|null | no |  |
| `dateCustomToAnchor` | string\|null | no |  |
| `dropdownValueField` | string\|null | no | Dataset field used as option value. |
| `dropdownLabelField` | string\|null | no | Dataset field used as option label. |

```json
{
  "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region",
  "isActive": true
}
```

Response **200**: uuid

```json
"4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
```

### deleteFilter — `DELETE /dashboard-filters/{id}`

Route: `id` (uuid)

Response **200**: bool

```json
true
```

### getFilterDropdownValues — `GET /dashboard-filters/{id}/dropdown-values`

Route: `id` (uuid)

Response **200**: DropdownOptionDto[] { value, label }

```json
[
  {
    "value": "GCC",
    "label": "GCC"
  }
]
```

Notes: Needs Use on the filter's dropdown dataset; row rule applies.

### getFilterDropdownOptions — `GET /dashboard-filters/{id}/dropdown-options`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `search` | string | no |  |
| `skip` | int | no |  |
| `take` | int | no |  |
| `values` | string[] | no | Repeat key. |

Response **200**: DropdownOptionsPageDto { items:[{value,label}], hasMore }

```json
{
  "items": [
    {
      "value": "GCC",
      "label": "GCC"
    }
  ],
  "hasMore": true
}
```

## Hierarchies

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listHierarchies` | GET | `/dashboard/semantic/hierarchies` | Viewer | yes | 200 |
| `listActiveHierarchies` | GET | `/dashboard/semantic/hierarchies/active` | Viewer | yes | 200 |
| `getHierarchy` | GET | `/dashboard/semantic/hierarchies/{id}` | Viewer | yes | 200 |
| `createHierarchy` | POST | `/dashboard/semantic/hierarchies` | DatasetAdmin | yes | 201 |
| `updateHierarchy` | PUT | `/dashboard/semantic/hierarchies/{id}` | DatasetAdmin | yes | 200 |
| `deleteHierarchy` | DELETE | `/dashboard/semantic/hierarchies/{id}` | DatasetAdmin | yes | 204 |
| `getDatasetHierarchyLinkMap` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/linkmap` | Viewer | yes | 200 |
| `validateDatasetHierarchyLink` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | Viewer | yes | 200 |
| `linkHierarchyToDataset` | POST | `/dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks` | DatasetAdmin | yes | 201 |
| `saveHierarchyLinkAliases` | PUT | `/dashboard/semantic/hierarchylinks/{id}/aliases` | DatasetAdmin | yes | 204 |
| `unlinkHierarchy` | DELETE | `/dashboard/semantic/hierarchylinks/{id}` | DatasetAdmin | yes | 204 |

### listHierarchies — `GET /dashboard/semantic/hierarchies`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `module` | string | no | Module code or GLOBAL. |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:DimensionHierarchy entity {id, code, hierarchyName, module, isActive, status, datasetDefinitionId, description, levels?, ...}[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
      "code": "HIER_LOCATION",
      "hierarchyName": "Location",
      "module": "GLOBAL",
      "isActive": true,
      "status": 0,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "description": null
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### listActiveHierarchies — `GET /dashboard/semantic/hierarchies/active`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `module` | string | no |  |

Response **200**: HierarchyDto[]

```json
[
  {
    "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
    "code": "HIER_LOCATION",
    "hierarchyName": "Location",
    "module": "GLOBAL",
    "isActive": true,
    "status": 0,
    "createdDate": "2026-11-19T08:00:00+00:00",
    "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "updatedDate": "2026-11-19T08:00:00+00:00",
    "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "levels": [
      {
        "level": 1,
        "displayName": "Region",
        "dimensionColumn": "Region",
        "datasetParameter": null
      }
    ],
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "description": null
  }
]
```

Notes: Unpaged active list with levels.

### getHierarchy — `GET /dashboard/semantic/hierarchies/{id}`

Route: `id` (uuid)

Response **200**: HierarchyDto { id, code, hierarchyName, module, isActive, status, createdDate, createdBy, updatedDate, updatedBy, levels:[{level,displayName,dimensionColumn,datasetParameter}], datasetDefinitionId, description }

```json
{
  "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "isActive": true,
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "levels": [
    {
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "datasetParameter": null
    }
  ],
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null
}
```

### createHierarchy — `POST /dashboard/semantic/hierarchies`

Body: **CreateHierarchyDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `code` | string | yes |  |
| `hierarchyName` | string | yes |  |
| `module` | string | yes | Module code or "GLOBAL" (shared). Non-GLOBAL is stamped with the call module. |
| `levels` | HierarchyLevelInput[] | yes |  |
| `levels[].level` | int | yes | 0-based or 1-based ordinal as used by the UI. |
| `levels[].displayName` | string | yes |  |
| `levels[].dimensionColumn` | string | yes | Dataset field name of this level. |
| `levels[].datasetParameter` | string\|null | no |  |
| `levels[].parentLevel` | int\|null | no |  |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `datasetDefinitionId` | uuid\|null | yes | Dashboard dataset (needs Manage). Key must be present (may be null). |
| `description` | string\|null | no |  |

```json
{
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "levels": [
    {
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "datasetParameter": null,
      "parentLevel": null
    },
    {
      "level": 2,
      "displayName": "Country",
      "dimensionColumn": "Country",
      "datasetParameter": null,
      "parentLevel": 1
    }
  ],
  "status": 0,
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null
}
```

Response **201**: uuid; Location header

```json
"7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a"
```

Notes: Body is the DTO directly (no wrapper). Needs Manage on datasetDefinitionId when set.

### updateHierarchy — `PUT /dashboard/semantic/hierarchies/{id}`

Route: `id` (uuid)

Body: **UpdateHierarchyDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | no | Overwritten with route id. |
| `code` | string | yes |  |
| `hierarchyName` | string | yes |  |
| `module` | string | yes | Module code or "GLOBAL" (shared). Non-GLOBAL is stamped with the call module. |
| `isActive` | bool | yes |  |
| `levels` | HierarchyLevelInput[] | yes |  |
| `levels[].level` | int | yes | 0-based or 1-based ordinal as used by the UI. |
| `levels[].displayName` | string | yes |  |
| `levels[].dimensionColumn` | string | yes | Dataset field name of this level. |
| `levels[].datasetParameter` | string\|null | no |  |
| `levels[].parentLevel` | int\|null | no |  |
| `status` | enum Status (int) | yes |  Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |
| `datasetDefinitionId` | uuid\|null | yes | Dashboard dataset (needs Manage). Key must be present (may be null). |
| `description` | string\|null | no |  |

```json
{
  "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "levels": [
    {
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "datasetParameter": null,
      "parentLevel": null
    },
    {
      "level": 2,
      "displayName": "Country",
      "dimensionColumn": "Country",
      "datasetParameter": null,
      "parentLevel": 1
    }
  ],
  "status": 0,
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null,
  "isActive": true
}
```

Response **200**: bool (always true)

```json
true
```

### deleteHierarchy — `DELETE /dashboard/semantic/hierarchies/{id}`

Route: `id` (uuid)

Response **204**: empty

### getDatasetHierarchyLinkMap — `GET /dashboard/semantic/dashboard-datasets/{datasetId}/linkmap`

Route: `datasetId` (uuid)

Response **200**: DatasetLinkMapDto { queryId (=dataset id), dimensionColumns:[{columnName,displayName,isMapped}], linkedHierarchies:[{hierarchyId,code,hierarchyName,module,levels:[{level,dimensionColumn,displayName,datasetParameter,columnExistsInMeta}]}], unmappedColumns:string[] }

```json
{
  "queryId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dimensionColumns": [
    {
      "columnName": "Region",
      "displayName": "Region",
      "isMapped": true
    }
  ],
  "linkedHierarchies": [],
  "unmappedColumns": []
}
```

Notes: Needs dataset Use.

### validateDatasetHierarchyLink — `GET /dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}`

Route: `datasetId` (uuid), `hierarchyId` (uuid)

Response **200**: HierarchyLinkValidationResult { isValid, issues:[{level, hierarchyColumn, message, suggestedAlias}] }

```json
{
  "isValid": true,
  "issues": []
}
```

### linkHierarchyToDataset — `POST /dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks`

Route: `datasetId` (uuid)

Body: **DatasetHierarchyLinkRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `hierarchyId` | uuid | yes |  |

```json
{
  "hierarchyId": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a"
}
```

Response **201**: uuid (link id)

```json
"3e4f5a6b-7c8d-4e9f-a0b1-c2d3e4f5a6b7"
```

Notes: Needs Manage.

### saveHierarchyLinkAliases — `PUT /dashboard/semantic/hierarchylinks/{id}/aliases`

Route: `id` (uuid)

Body: **map<string,string\|null>**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `<hierarchyColumn>` | string\|null | no | Dataset field used for this level column; null clears. |

```json
{
  "Country": "CountryName",
  "Region": null
}
```

Response **204**: empty

Notes: Body is a plain JSON object (dictionary), no wrapper.

### unlinkHierarchy — `DELETE /dashboard/semantic/hierarchylinks/{id}`

Route: `id` (uuid)

Response **204**: empty

## DrillPaths

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listDrillPaths` | GET | `/dashboard/drillpaths` | Viewer | yes | 200 |
| `createDrillPath` | POST | `/dashboard/drillpaths` | Builder | yes | 201 |
| `updateDrillPath` | PUT | `/dashboard/drillpaths/{id}` | Builder | yes | 200 |
| `deleteDrillPath` | DELETE | `/dashboard/drillpaths/{id}` | Builder | yes | 200 |

### listDrillPaths — `GET /dashboard/drillpaths`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | yes | REQUIRED (400 if missing). |

Response **200**: DrillDownPath entity[] { id, dashboardId, name, levelsJson, isActive, ... }

```json
[
  {
    "id": "d4e5f6a7-b8c9-4d0e-9f1a-2b3c4d5e6f7a",
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "name": "Region > Country",
    "levelsJson": "[{\"level\":0,\"label\":\"Region\",\"groupByField\":\"Region\"},{\"level\":1,\"label\":\"Country\",\"groupByField\":\"Country\"}]",
    "isActive": true
  }
]
```

### createDrillPath — `POST /dashboard/drillpaths`

Body: **CreateDrillDownPathCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | yes |  |
| `name` | string | yes |  |
| `levelsJson` | string | yes | JSON array STRING of levels: [{"level":0,"label":"Region","groupByField":"Region"}, ...]. |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "name": "Region > Country",
  "levelsJson": "[{\"level\":0,\"label\":\"Region\",\"groupByField\":\"Region\"},{\"level\":1,\"label\":\"Country\",\"groupByField\":\"Country\"}]"
}
```

Response **201**: uuid

```json
"d4e5f6a7-b8c9-4d0e-9f1a-2b3c4d5e6f7a"
```

### updateDrillPath — `PUT /dashboard/drillpaths/{id}`

Route: `id` (uuid)

Body: **UpdateDrillDownPathCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | no | Overwritten with route id. |
| `name` | string | yes |  |
| `levelsJson` | string | yes | JSON array string. |
| `isActive` | bool | yes |  |

```json
{
  "id": "d4e5f6a7-b8c9-4d0e-9f1a-2b3c4d5e6f7a",
  "name": "Region > Country",
  "levelsJson": "[{\"level\":0,\"label\":\"Region\",\"groupByField\":\"Region\"}]",
  "isActive": true
}
```

Response **200**: {} (MediatR Unit)

```json
{}
```

### deleteDrillPath — `DELETE /dashboard/drillpaths/{id}`

Route: `id` (uuid)

Response **200**: { success:bool, message:string }

```json
{
  "success": true,
  "message": "Drill path deleted successfully"
}
```

## Metrics

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listMetrics` | GET | `/dashboard/metrics` | Viewer | yes | 200 |
| `getMetric` | GET | `/dashboard/metrics/{id}` | Viewer | yes | 200 |
| `createMetric` | POST | `/dashboard/metrics` | DatasetAdmin | yes | 201 |
| `updateMetric` | PUT | `/dashboard/metrics/{id}` | DatasetAdmin | yes | 200 |
| `deleteMetric` | DELETE | `/dashboard/metrics/{id}` | DatasetAdmin | yes | 200 |

### listMetrics — `GET /dashboard/metrics`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `moduleCode` | string | no |  |

Response **200**: Metric entity[] { id, moduleCode, code, displayName, description, category, queryId, datasetDefinitionId, valueField, aggregation, defaultFilters, format:int, decimalPlaces, unitPrefix, unitSuffix, targetValue, warnAt, dangerAt, higherIsBetter, isActive, isDeleted, ... }

```json
[
  {
    "id": "5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e",
    "moduleCode": "SALES",
    "code": "TOTAL_SALES",
    "displayName": "Total sales",
    "description": null,
    "category": "Sales",
    "queryId": "00000000-0000-0000-0000-000000000000",
    "valueField": "Amount",
    "aggregation": "SUM",
    "defaultFilters": null,
    "format": 1,
    "decimalPlaces": 2,
    "unitPrefix": "$",
    "unitSuffix": null,
    "targetValue": 1000000,
    "warnAt": 800000,
    "dangerAt": 500000,
    "higherIsBetter": true,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "isActive": true,
    "isDeleted": false
  }
]
```

Notes: Unpaged. Also filtered by the call module.

### getMetric — `GET /dashboard/metrics/{id}`

Route: `id` (uuid)

Response **200**: Metric entity

```json
{
  "id": "5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e",
  "moduleCode": "SALES",
  "code": "TOTAL_SALES",
  "displayName": "Total sales",
  "description": null,
  "category": "Sales",
  "queryId": "00000000-0000-0000-0000-000000000000",
  "valueField": "Amount",
  "aggregation": "SUM",
  "defaultFilters": null,
  "format": 1,
  "decimalPlaces": 2,
  "unitPrefix": "$",
  "unitSuffix": null,
  "targetValue": 1000000,
  "warnAt": 800000,
  "dangerAt": 500000,
  "higherIsBetter": true,
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "isActive": true,
  "isDeleted": false
}
```

Notes: Needs Use on the metric dataset.

### createMetric — `POST /dashboard/metrics`

Body: **CreateMetricCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `metric` | CreateMetricDto | yes | WRAPPER: body is {"metric":{...}}. |
| `metric.moduleCode` | string | yes | Overwritten with the call module. |
| `metric.code` | string | yes |  |
| `metric.displayName` | string | yes |  |
| `metric.description` | string\|null | no |  |
| `metric.category` | string | yes |  |
| `metric.queryId` | uuid | yes | Embed: must be "00000000-0000-0000-0000-000000000000" (OSOS query ids refused). |
| `metric.valueField` | string | yes | Dataset field aggregated. |
| `metric.aggregation` | string | yes | SUM\|COUNT\|AVG\|MIN\|MAX\|AVG_PER |
| `metric.defaultFilters` | string\|null | no | JSON string. |
| `metric.format` | enum MetricFormat (int) | yes |  Number=0, Currency=1, Percent=2, Days=3, Ratio=4 |
| `metric.decimalPlaces` | int\|null | no |  |
| `metric.unitPrefix` | string\|null | no |  |
| `metric.unitSuffix` | string\|null | no |  |
| `metric.targetValue` | double\|null | no |  |
| `metric.warnAt` | double\|null | no |  |
| `metric.dangerAt` | double\|null | no |  |
| `metric.higherIsBetter` | bool | yes |  |
| `metric.datasetDefinitionId` | uuid | yes | Embed: REQUIRED Dashboard dataset (needs Manage). |

```json
{
  "metric": {
    "moduleCode": "SALES",
    "code": "TOTAL_SALES",
    "displayName": "Total sales",
    "description": null,
    "category": "Sales",
    "queryId": "00000000-0000-0000-0000-000000000000",
    "valueField": "Amount",
    "aggregation": "SUM",
    "defaultFilters": null,
    "format": 1,
    "decimalPlaces": 2,
    "unitPrefix": "$",
    "unitSuffix": null,
    "targetValue": 1000000,
    "warnAt": 800000,
    "dangerAt": 500000,
    "higherIsBetter": true,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
  }
}
```

Response **201**: uuid

```json
"5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e"
```

### updateMetric — `PUT /dashboard/metrics/{id}`

Route: `id` (uuid)

Body: **UpdateMetricCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `metric` | UpdateMetricDto | yes | WRAPPER: body is {"metric":{...}}. code/moduleCode immutable. |
| `metric.id` | uuid | no | Overwritten with route id. |
| `metric.displayName` | string | yes |  |
| `metric.description` | string\|null | no |  |
| `metric.category` | string | yes |  |
| `metric.queryId` | uuid | yes | Embed: must be "00000000-0000-0000-0000-000000000000" (OSOS query ids refused). |
| `metric.valueField` | string | yes | Dataset field aggregated. |
| `metric.aggregation` | string | yes | SUM\|COUNT\|AVG\|MIN\|MAX\|AVG_PER |
| `metric.defaultFilters` | string\|null | no | JSON string. |
| `metric.format` | enum MetricFormat (int) | yes |  Number=0, Currency=1, Percent=2, Days=3, Ratio=4 |
| `metric.decimalPlaces` | int\|null | no |  |
| `metric.unitPrefix` | string\|null | no |  |
| `metric.unitSuffix` | string\|null | no |  |
| `metric.targetValue` | double\|null | no |  |
| `metric.warnAt` | double\|null | no |  |
| `metric.dangerAt` | double\|null | no |  |
| `metric.higherIsBetter` | bool | yes |  |
| `metric.isActive` | bool | yes |  |
| `metric.datasetDefinitionId` | uuid | yes | Embed: required. |

```json
{
  "metric": {
    "id": "5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e",
    "displayName": "Total sales",
    "description": null,
    "category": "Sales",
    "queryId": "00000000-0000-0000-0000-000000000000",
    "valueField": "Amount",
    "aggregation": "SUM",
    "defaultFilters": null,
    "format": 1,
    "decimalPlaces": 2,
    "unitPrefix": "$",
    "unitSuffix": null,
    "targetValue": 1000000,
    "warnAt": 800000,
    "dangerAt": 500000,
    "higherIsBetter": true,
    "isActive": true,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
  }
}
```

Response **200**: {} (MediatR Unit)

```json
{}
```

### deleteMetric — `DELETE /dashboard/metrics/{id}`

Route: `id` (uuid)

Response **200**: { success:bool, message:string }

```json
{
  "success": true,
  "message": ""
}
```

Notes: success=false with a message when a widget still uses the metric (still HTTP 200).

## Dashboards

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `getDashboard` | GET | `/dashboard/{id}` | Viewer | yes | 200 |
| `createDashboard` | POST | `/dashboard` | Builder | yes | 201 |
| `updateDashboard` | PUT | `/dashboard/{id}` | Builder | yes | 200 |
| `deleteDashboard` | DELETE | `/dashboard/{id}` | Builder | yes | 200 |
| `cloneDashboard` | POST | `/dashboard/child` | Builder | yes | 201 |
| `saveDashboardLayout` | PUT | `/dashboard/{id}/layout` | Builder | yes | 200 |
| `saveDashboard` | PUT | `/dashboard/{id}/save` | Builder | yes | 200 |
| `shareDashboard` | POST | `/dashboard/{id}/share` | Builder | yes | 200 |
| `unshareDashboard` | DELETE | `/dashboard/{id}/share` | Builder | yes | 200 |
| `getDashboardPermissions` | GET | `/dashboard/{id}/permissions` | Viewer | yes | 200 |
| `checkDashboardNameExists` | GET | `/dashboard/validator/name/{name}` | Viewer | yes | 200 |
| `getRequiredDatasets` | POST | `/dashboard/required-datasets` | Viewer | yes | 200 |
| `publishDashboard` | POST | `/dashboard/{id}/publish` | Builder | yes | 200 |
| `rollbackDashboard` | POST | `/dashboard/{id}/rollback` | Builder | yes | 200 |
| `listDashboardVersions` | GET | `/dashboard/{id}/versions` | Viewer | yes | 200 |
| `compareDashboardVersions` | GET | `/dashboard/{id}/versions/compare` | Viewer | yes | 200 |
| `getAssignedFilters` | GET | `/dashboard/{id}/assigned-filters` | Viewer | yes | 200 |
| `saveAssignedFilters` | PUT | `/dashboard/{id}/assigned-filters` | Builder | yes | 200 |

### getDashboard — `GET /dashboard/{id}`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `editMode` | bool | yes | REQUIRED (400 if missing). true = builder (current draft, needs Edit grant); false = viewer (published snapshot, needs View). |

Response **200**: DashboardDetailDto { id, code, name, description, moduleCode, isShared, isDefault, isChild, parentDashboardId, tags, publishState, currentVersion, publishedVersion, layout:{dashboardId,layoutData,gridColumns,rowHeightPx,version,...}\|null, widgets:WidgetDto[], permissions:DashboardPermissionDto[], canEdit, canClone, status, createdDate, createdBy, updatedDate, updatedBy }

```json
{
  "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": true,
  "isDefault": false,
  "isChild": false,
  "parentDashboardId": null,
  "tags": "sales",
  "publishState": 1,
  "currentVersion": 2,
  "publishedVersion": 2,
  "layout": {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
    "gridColumns": 12,
    "rowHeightPx": 100,
    "version": 2
  },
  "widgets": [
    {
      "id": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
      "title": "Sales by region",
      "chartTemplateCode": "BAR_VERTICAL",
      "widgetMode": 0,
      "queryId": null,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
      "widgetFormatJson": "{}",
      "metricId": null,
      "dimensionField": null,
      "displayOrder": 0,
      "refreshIntervalSeconds": null,
      "drillDownEnabled": false,
      "drillConfigs": [],
      "hierarchyId": null,
      "allowedPivotHierarchies": null,
      "allowMultiAxis": false,
      "allowCommonFilter": true
    }
  ],
  "permissions": [
    {
      "id": "aa11bb22-cc33-4d44-8e55-ff6677889900",
      "principalType": 1,
      "principalId": "SALES_MANAGER",
      "grant": "100000",
      "grantedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
    }
  ],
  "canEdit": true,
  "canClone": true,
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:30:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
}
```

Notes: permissions[].principalId for users is the Dashboard GUID here (not mapped back); use getDashboardPermissions for product ids.

### createDashboard — `POST /dashboard`

Body: **CreateDashboardDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `code` | string | yes |  |
| `name` | string | yes |  |
| `description` | string\|null | no |  |
| `moduleCode` | string | yes | Overwritten with the call module unless "GLOBAL" (shown in every module). |
| `isShared` | bool | yes |  |
| `isDefault` | bool | yes |  |
| `tags` | string\|null | no |  |
| `status` | enum Status (int) | yes | 0 = Active (published list requires Active). Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |

```json
{
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": false,
  "isDefault": false,
  "tags": "sales",
  "status": 0
}
```

Response **201**: uuid; Location header

```json
"9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5"
```

Notes: Caller becomes owner. New dashboards are Draft. Licence MaxDashboards enforced (403).

### updateDashboard — `PUT /dashboard/{id}`

Route: `id` (uuid)

Body: **UpdateDashboardDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | no | Overwritten with route id. |
| `code` | string | yes |  |
| `name` | string | yes |  |
| `description` | string\|null | no |  |
| `moduleCode` | string | yes | Overwritten with the call module unless "GLOBAL" (shown in every module). |
| `isShared` | bool | yes |  |
| `isDefault` | bool | yes |  |
| `tags` | string\|null | no |  |
| `status` | enum Status (int) | yes | 0 = Active (published list requires Active). Active=0, Inactive=1, Removed=2, Hide=3, Reject=4, Ended=5, Deprecated=6, Archived=7, … |

```json
{
  "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": false,
  "isDefault": false,
  "tags": "sales",
  "status": 0
}
```

Response **200**: {} (MediatR Unit)

```json
{}
```

Notes: Needs Edit grant.

### deleteDashboard — `DELETE /dashboard/{id}`

Route: `id` (uuid)

Response **200**: { isDeleted:bool }

```json
{
  "isDeleted": true
}
```

Notes: Owner or Delete grant. Soft delete.

### cloneDashboard — `POST /dashboard/child`

Body: **CreateChildDashboardDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `parentDashboardId` | uuid | yes | Dashboard to clone (needs Clone grant). |
| `name` | string\|null | no |  |
| `code` | string\|null | no |  |
| `description` | string\|null | no |  |
| `tags` | string\|null | no |  |

```json
{
  "parentDashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "name": "Sales overview (copy)",
  "code": "SALES_OVERVIEW_COPY",
  "description": null,
  "tags": null
}
```

Response **201**: uuid

```json
"b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e"
```

Notes: Clone / child dashboard. Needs Clone grant on the parent.

### saveDashboardLayout — `PUT /dashboard/{id}/layout`

Route: `id` (uuid)

Body: **SaveLayoutCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | no | Overwritten with route id. |
| `layoutData` | string | yes | JSON STRING: [{"widgetId":"..","x":0,"y":0,"cols":6,"rows":4}] |
| `gridColumns` | int | yes | e.g. 12 |
| `rowHeightPx` | int | yes | e.g. 100 |
| `version` | int | yes | Current layout version (optimistic concurrency). |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
  "gridColumns": 12,
  "rowHeightPx": 100,
  "version": 1
}
```

Response **200**: {} (MediatR Unit)

```json
{}
```

### saveDashboard — `PUT /dashboard/{id}/save`

Route: `id` (uuid)

Body: **SaveDashboardDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboard` | UpdateDashboardDto\|null | no | Header; null = unchanged. |
| `widgets` | SaveDashboardWidgetDto[]\|null | no | Each like AddWidgetDto (without dashboardId) plus id (null = new) and clientId. |
| `widgets[].id` | uuid\|null | no | null = new widget. |
| `widgets[].clientId` | string\|null | no | Temporary id used in layout.layoutData; returned mapped in widgetIds. |
| `widgets[].title` | string | yes |  |
| `widgets[].chartTemplateCode` | string | yes | From GET /dashboard/charttemplates, e.g. BAR_VERTICAL, LINE, PIE, DONUT, KPI_CARD, TABLE, AREA, GAUGE... |
| `widgets[].widgetMode` | enum WidgetMode (int) | yes |  Raw=0, Metric=1 |
| `widgets[].queryId` | uuid\|null | no | Embed: must be null. |
| `widgets[].datasetDefinitionId` | uuid\|null | no | Raw mode: the Dashboard dataset (caller needs dataset Use). |
| `widgets[].widgetConfigJson` | string\|null | no | WidgetConfig as a JSON STRING: {labelField,valueField,groupByField,groupByField2,aggregation,filters:[{field,operator,value}],topN,sortBy,sortDir,xFields,yFields,measures:[{field,aggregation}],...} |
| `widgets[].widgetFormatJson` | string\|null | no | Format JSON string (validated). |
| `widgets[].metricId` | uuid\|null | no | Metric mode: metric id. |
| `widgets[].dimensionField` | string\|null | no | Metric mode: group-by field. |
| `widgets[].drillDownEnabled` | bool | yes |  |
| `widgets[].drillConfigs` | WidgetDrillConfigDto[]\|null | no | [{fieldIndex:int (1-based), fieldName:string}]. Update: null = unchanged, [] = clear. |
| `widgets[].hierarchyId` | uuid\|null | no |  |
| `widgets[].allowedPivotHierarchies` | string[]\|null | no |  |
| `widgets[].allowMultiAxis` | bool | no | Default false. |
| `widgets[].allowCommonFilter` | bool | no | Default true. |
| `widgets[].limit` | int\|null | no | Top-N. |
| `widgets[].refreshIntervalSeconds` | int\|null | no |  |
| `deletedWidgetIds` | uuid[]\|null | no |  |
| `layout` | object\|null | no | {layoutData:string, gridColumns:int, rowHeightPx:int, version:int} |
| `filters` | AssignedFilterDto[]\|null | no | [{filterDefinitionId, displayOrder, defaultValueOverrideJson}] |

```json
{
  "dashboard": null,
  "widgets": [
    {
      "id": null,
      "clientId": "new-1",
      "title": "Sales by region",
      "chartTemplateCode": "BAR_VERTICAL",
      "widgetMode": 0,
      "queryId": null,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
      "widgetFormatJson": null,
      "metricId": null,
      "dimensionField": null,
      "drillDownEnabled": false,
      "drillConfigs": null,
      "hierarchyId": null,
      "allowedPivotHierarchies": null,
      "allowMultiAxis": false,
      "allowCommonFilter": true,
      "limit": 10,
      "refreshIntervalSeconds": null
    }
  ],
  "deletedWidgetIds": [],
  "layout": {
    "layoutData": "[{\"widgetId\":\"new-1\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
    "gridColumns": 12,
    "rowHeightPx": 100,
    "version": 1
  },
  "filters": [
    {
      "filterDefinitionId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
      "displayOrder": 0,
      "defaultValueOverrideJson": null
    }
  ]
}
```

Response **200**: { dashboard:DashboardDetailDto (edit view), widgetIds:map<clientId,uuid> }

```json
{
  "dashboard": {
    "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "code": "SALES_OVERVIEW",
    "name": "Sales overview",
    "description": "Monthly sales",
    "moduleCode": "SALES",
    "isShared": true,
    "isDefault": false,
    "isChild": false,
    "parentDashboardId": null,
    "tags": "sales",
    "publishState": 1,
    "currentVersion": 2,
    "publishedVersion": 2,
    "layout": {
      "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
      "gridColumns": 12,
      "rowHeightPx": 100,
      "version": 2
    },
    "widgets": [
      {
        "id": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        "title": "Sales by region",
        "chartTemplateCode": "BAR_VERTICAL",
        "widgetMode": 0,
        "queryId": null,
        "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
        "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
        "widgetFormatJson": "{}",
        "metricId": null,
        "dimensionField": null,
        "displayOrder": 0,
        "refreshIntervalSeconds": null,
        "drillDownEnabled": false,
        "drillConfigs": [],
        "hierarchyId": null,
        "allowedPivotHierarchies": null,
        "allowMultiAxis": false,
        "allowCommonFilter": true
      }
    ],
    "permissions": [
      {
        "id": "aa11bb22-cc33-4d44-8e55-ff6677889900",
        "principalType": 1,
        "principalId": "SALES_MANAGER",
        "grant": "100000",
        "grantedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
      }
    ],
    "canEdit": true,
    "canClone": true,
    "status": 0,
    "createdDate": "2026-11-19T08:00:00+00:00",
    "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "updatedDate": "2026-11-19T08:30:00+00:00",
    "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
  },
  "widgetIds": {
    "new-1": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
  }
}
```

Notes: One transaction: header, widgets add/update/delete, layout, assigned filters. Needs Edit; widget datasets need Use.

### shareDashboard — `POST /dashboard/{id}/share`

Route: `id` (uuid)

Body: **ShareDashboardCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | no | Overwritten with route id. |
| `shares` | ShareEntry[] | yes | Upserts per principal. |
| `shares[].principalType` | enum PrincipalType (int) | yes |  User=0, Role=1 |
| `shares[].principalId` | string | yes | Role name or product user id (mapped). |
| `shares[].grant` | string | yes | Dashboard grant string: exactly 6 chars of 0/1, one per DashboardGrant position: [0]=View [1]=Edit [2]=Delete [3]=Share [4]=Export [5]=Clone. "100000" = view only, "111111" = everything. Pattern ^[01]{6}$. Not validated here: always send 6 chars. |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "shares": [
    {
      "principalType": 1,
      "principalId": "SALES_MANAGER",
      "grant": "100000"
    },
    {
      "principalType": 0,
      "principalId": "u-42",
      "grant": "110010"
    }
  ]
}
```

Response **200**: uuid[] (permission ids)

```json
[
  "aa11bb22-cc33-4d44-8e55-ff6677889900"
]
```

Notes: Owner only. Upsert per principal; sets isShared=true. Product user ids are mapped.

### unshareDashboard — `DELETE /dashboard/{id}/share`

Route: `id` (uuid)

Body: **UnshareDashboardCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | no | Overwritten with route id. |
| `principalType` | enum PrincipalType (int) | yes |  User=0, Role=1 |
| `principalId` | string | yes | Role name or product user id. |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "principalType": 0,
  "principalId": "u-42"
}
```

Response **200**: {} (MediatR Unit)

```json
{}
```

Notes: DELETE WITH a JSON body ([FromBody]). Owner only. Java/PHP HTTP clients must allow a DELETE body.

### getDashboardPermissions — `GET /dashboard/{id}/permissions`

Route: `id` (uuid)

Response **200**: DashboardPermissionDto[] { id, principalType:int, principalId (product user id / role name), grant, grantedBy:uuid }

```json
[
  {
    "id": "aa11bb22-cc33-4d44-8e55-ff6677889900",
    "principalType": 1,
    "principalId": "SALES_MANAGER",
    "grant": "100000",
    "grantedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
  }
]
```

### checkDashboardNameExists — `GET /dashboard/validator/name/{name}`

Route: `name` (string)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `excludeId` | uuid | no | Dashboard to ignore (edit). |

Response **200**: bool (true = name already used)

```json
false
```

Notes: URL-encode the name.

### getRequiredDatasets — `POST /dashboard/required-datasets`

Body: **GetRequiredDatasetsQuery**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardIds` | uuid[] | yes |  |

```json
{
  "dashboardIds": [
    "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5"
  ]
}
```

Response **200**: DashboardRequiredDatasetDto[] { dashboardId, queryId }

```json
[
  {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "queryId": "00000000-0000-0000-0000-000000000000"
  }
]
```

Notes: Read POST. Lists legacy OSOS query ids per dashboard; mostly empty/zero on embed.

### publishDashboard — `POST /dashboard/{id}/publish`

Route: `id` (uuid)

Body: **PublishDashboardCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | no | Overwritten with route id. |
| `changeNote` | string | yes |  |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "changeNote": "Published"
}
```

Response **200**: { versionNumber:int, versionId:uuid }

```json
{
  "versionNumber": 1,
  "versionId": "e5f6a7b8-c9d0-4e1f-8a2b-3c4d5e6f7a8b"
}
```

Notes: Needs Edit. Published + status Active = visible in published list / hub.

### rollbackDashboard — `POST /dashboard/{id}/rollback`

Route: `id` (uuid)

Body: **RollbackDashboardCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `dashboardId` | uuid | no | Overwritten with route id. |
| `targetVersionNumber` | int | yes |  |

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "targetVersionNumber": 1
}
```

Response **200**: { versionNumber:int, versionId:uuid }

```json
{
  "versionNumber": 3,
  "versionId": "f6a7b8c9-d0e1-4f2a-9b3c-4d5e6f7a8b9c"
}
```

### listDashboardVersions — `GET /dashboard/{id}/versions`

Route: `id` (uuid)

Response **200**: DashboardVersionSummaryDto[] { id, versionNumber, changeNote, state, createdByName, createdAt:datetime, isCurrentPublished }

```json
[
  {
    "id": "e5f6a7b8-c9d0-4e1f-8a2b-3c4d5e6f7a8b",
    "versionNumber": 1,
    "changeNote": "Published",
    "state": "Published",
    "createdByName": "Nimal Perera",
    "createdAt": "2026-11-19T08:30:00",
    "isCurrentPublished": true
  }
]
```

### compareDashboardVersions — `GET /dashboard/{id}/versions/compare`

Route: `id` (uuid)

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `a` | int | yes | Version number A (REQUIRED). |
| `b` | int | yes | Version number B (REQUIRED). |

Response **200**: { versionA:{versionNumber,changeNote,state,createdAt,widgets:WidgetSnapshot[],layoutJson}, versionB:{...}, diffs:[{widgetTitle, diffType, fieldChanged, oldValue, newValue}] }

```json
{
  "versionA": {
    "versionNumber": 1,
    "changeNote": "Published",
    "state": "Published",
    "createdAt": "2026-11-19T08:30:00",
    "widgets": [],
    "layoutJson": "[]"
  },
  "versionB": {
    "versionNumber": 2,
    "changeNote": "Added chart",
    "state": "Published",
    "createdAt": "2026-11-19T09:30:00",
    "widgets": [],
    "layoutJson": "[]"
  },
  "diffs": [
    {
      "widgetTitle": "Sales by region",
      "diffType": "Added",
      "fieldChanged": null,
      "oldValue": null,
      "newValue": null
    }
  ]
}
```

### getAssignedFilters — `GET /dashboard/{id}/assigned-filters`

Route: `id` (uuid)

Response **200**: ResolvedFilterDto[] { filterName, displayName, filterBehavior, valueType:int, resolvedDefaultValue:any, dropdownDatasetId, dropdownSqlQuery, displayOrder, renderMode, quickPresetsJson, defaultPreset, filterId }

```json
[
  {
    "filterName": "Region",
    "displayName": "Region",
    "filterBehavior": "multiselect",
    "valueType": 4,
    "resolvedDefaultValue": null,
    "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "dropdownSqlQuery": null,
    "displayOrder": 0,
    "renderMode": null,
    "quickPresetsJson": null,
    "defaultPreset": null,
    "filterId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
  }
]
```

### saveAssignedFilters — `PUT /dashboard/{id}/assigned-filters`

Route: `id` (uuid)

Body: **AssignedFilterDto[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].filterDefinitionId` | uuid | yes |  |
| `[].displayOrder` | int | yes |  |
| `[].defaultValueOverrideJson` | string\|null | no | JSON string override of the default. |

```json
[
  {
    "filterDefinitionId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
    "displayOrder": 0,
    "defaultValueOverrideJson": null
  }
]
```

Response **200**: bool

```json
true
```

Notes: Replaces the dashboard filter bar.

## Widgets

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listChartTemplates` | GET | `/dashboard/charttemplates` | Viewer | yes | 200 |
| `getWidgetDataBatch` | POST | `/dashboard/widgets/data` | Viewer | yes | 200 |
| `addWidget` | POST | `/dashboard/widgets` | Builder | yes | 201 |
| `updateWidget` | PUT | `/dashboard/widgets/{id}` | Builder | yes | 200 |
| `deleteWidget` | DELETE | `/dashboard/widgets/{id}` | Builder | yes | 200 |
| `getWidgetData` | POST | `/dashboard/widgets/{id}/data` | Viewer | yes | 200 |
| `drillDownWidget` | POST | `/dashboard/widgets/{id}/drilldown` | Viewer | yes | 200 |
| `getWidgetDrillableFields` | GET | `/dashboard/widgets/{id}/drillable-fields` | Viewer | yes | 200 |
| `getWidgetHierarchyFieldMap` | GET | `/dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | Viewer | yes | 200 |
| `crossDrillDownWidget` | POST | `/dashboard/widgets/{id}/crossdrilldown` | Viewer | yes | 200 |

### listChartTemplates — `GET /dashboard/charttemplates`

Response **200**: ChartTemplate entity[] { id:int, code, displayName, category, iconClass, optionTemplate, requiredFields, optionalFields, dataShape:int, supportsDrillDown, supportsSharedHierarchyDrillDown, supportsCustomLevelDrillDown, requiresGroupingForDrillDown, supportsStackedGrouping, limitPolicy:int, aggregationPushdown, isActive, sortOrder }

```json
[
  {
    "id": 1,
    "code": "BAR_VERTICAL",
    "displayName": "Bar",
    "category": "Bar",
    "iconClass": null,
    "optionTemplate": "{}",
    "requiredFields": "[\"labelField\",\"valueField\"]",
    "optionalFields": null,
    "dataShape": 0,
    "supportsDrillDown": true,
    "supportsSharedHierarchyDrillDown": true,
    "supportsCustomLevelDrillDown": false,
    "requiresGroupingForDrillDown": false,
    "supportsStackedGrouping": false,
    "limitPolicy": 1,
    "aggregationPushdown": true,
    "isActive": true,
    "sortOrder": 1
  }
]
```

Notes: Widget library (codes for chartTemplateCode).

### getWidgetDataBatch — `POST /dashboard/widgets/data`

Body: **WidgetDataBatchItem[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].widgetId` | uuid | yes |  |
| `[].runtimeFilters` | WidgetFilter[]\|null | no | [{field:string, operator:string, value:string}]; operators: = != > >= < <= contains startswith "not contains" in isnull isnotnull. |
| `[].page` | int | no | 1-based, default 1. |
| `[].pageSize` | int | no | 0 = all (default). |
| `[].preview` | bool | no | Builder sample mode, default false. |

```json
[
  {
    "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
    "runtimeFilters": [
      {
        "field": "Region",
        "operator": "in",
        "value": "GCC,EU"
      }
    ],
    "page": 1,
    "pageSize": 0,
    "preview": false
  }
]
```

Response **200**: WidgetDataBatchResult[] { widgetId, status:int (HTTP status of that widget), data:UniversalDataset\|null, message:string\|null }

```json
[
  {
    "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
    "status": 200,
    "data": {
      "rawRows": [],
      "xyPayload": {
        "...": "chart payload per dataShape"
      },
      "metadata": {
        "dataShape": 0,
        "totalRows": 4,
        "executionMs": 35,
        "drillLevel": 0,
        "drillContext": [],
        "pageNumber": 0,
        "pageSize": 0,
        "totalPages": 0,
        "columnTotals": null,
        "refreshIntervalSeconds": null,
        "limitApplied": null,
        "effectiveLimit": 10,
        "valueIsPercent": false,
        "drillMode": 0,
        "crossHierarchyContext": null
      },
      "metricMeta": null
    },
    "message": null
  }
]
```

Notes: Each widget succeeds/fails on its own.

### addWidget — `POST /dashboard/widgets`

Body: **AddWidgetCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `widget` | AddWidgetDto | yes | WRAPPER: body is {"widget":{...}}. |
| `widget.dashboardId` | uuid | yes |  |
| `widget.title` | string | yes |  |
| `widget.chartTemplateCode` | string | yes | From GET /dashboard/charttemplates, e.g. BAR_VERTICAL, LINE, PIE, DONUT, KPI_CARD, TABLE, AREA, GAUGE... |
| `widget.widgetMode` | enum WidgetMode (int) | yes |  Raw=0, Metric=1 |
| `widget.queryId` | uuid\|null | no | Embed: must be null. |
| `widget.datasetDefinitionId` | uuid\|null | no | Raw mode: the Dashboard dataset (caller needs dataset Use). |
| `widget.widgetConfigJson` | string\|null | no | WidgetConfig as a JSON STRING: {labelField,valueField,groupByField,groupByField2,aggregation,filters:[{field,operator,value}],topN,sortBy,sortDir,xFields,yFields,measures:[{field,aggregation}],...} |
| `widget.widgetFormatJson` | string\|null | no | Format JSON string (validated). |
| `widget.metricId` | uuid\|null | no | Metric mode: metric id. |
| `widget.dimensionField` | string\|null | no | Metric mode: group-by field. |
| `widget.drillDownEnabled` | bool | yes |  |
| `widget.drillConfigs` | WidgetDrillConfigDto[]\|null | no | [{fieldIndex:int (1-based), fieldName:string}]. Update: null = unchanged, [] = clear. |
| `widget.hierarchyId` | uuid\|null | no |  |
| `widget.allowedPivotHierarchies` | string[]\|null | no |  |
| `widget.allowMultiAxis` | bool | no | Default false. |
| `widget.allowCommonFilter` | bool | no | Default true. |
| `widget.limit` | int\|null | no | Top-N. |
| `widget.refreshIntervalSeconds` | int\|null | no |  |

```json
{
  "widget": {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "title": "Sales by region",
    "chartTemplateCode": "BAR_VERTICAL",
    "widgetMode": 0,
    "queryId": null,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
    "widgetFormatJson": null,
    "metricId": null,
    "dimensionField": null,
    "drillDownEnabled": false,
    "drillConfigs": null,
    "hierarchyId": null,
    "allowedPivotHierarchies": null,
    "allowMultiAxis": false,
    "allowCommonFilter": true,
    "limit": 10,
    "refreshIntervalSeconds": null
  }
}
```

Response **201**: uuid; Location header

```json
"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
```

Notes: Body MUST be wrapped: {"widget":{...}}. Needs Edit on the dashboard and Use on the dataset.

### updateWidget — `PUT /dashboard/widgets/{id}`

Route: `id` (uuid)

Body: **UpdateWidgetCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `widget` | UpdateWidgetDto | yes | WRAPPER: body is {"widget":{...}}. |
| `widget.widgetId` | uuid | no | Overwritten with route id. |
| `widget.title` | string | yes |  |
| `widget.chartTemplateCode` | string | yes | From GET /dashboard/charttemplates, e.g. BAR_VERTICAL, LINE, PIE, DONUT, KPI_CARD, TABLE, AREA, GAUGE... |
| `widget.widgetMode` | enum WidgetMode (int) | yes |  Raw=0, Metric=1 |
| `widget.queryId` | uuid\|null | no | Embed: must be null. |
| `widget.datasetDefinitionId` | uuid\|null | no | Raw mode: the Dashboard dataset (caller needs dataset Use). |
| `widget.widgetConfigJson` | string\|null | no | WidgetConfig as a JSON STRING: {labelField,valueField,groupByField,groupByField2,aggregation,filters:[{field,operator,value}],topN,sortBy,sortDir,xFields,yFields,measures:[{field,aggregation}],...} |
| `widget.widgetFormatJson` | string\|null | no | Format JSON string (validated). |
| `widget.metricId` | uuid\|null | no | Metric mode: metric id. |
| `widget.dimensionField` | string\|null | no | Metric mode: group-by field. |
| `widget.drillDownEnabled` | bool | yes |  |
| `widget.drillConfigs` | WidgetDrillConfigDto[]\|null | no | [{fieldIndex:int (1-based), fieldName:string}]. Update: null = unchanged, [] = clear. |
| `widget.hierarchyId` | uuid\|null | no |  |
| `widget.allowedPivotHierarchies` | string[]\|null | no |  |
| `widget.allowMultiAxis` | bool | no | Default false. |
| `widget.allowCommonFilter` | bool | no | Default true. |
| `widget.limit` | int\|null | no | Top-N. |
| `widget.refreshIntervalSeconds` | int\|null | no |  |

```json
{
  "widget": {
    "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
    "title": "Sales by region",
    "chartTemplateCode": "BAR_VERTICAL",
    "widgetMode": 0,
    "queryId": null,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
    "widgetFormatJson": null,
    "metricId": null,
    "dimensionField": null,
    "drillDownEnabled": false,
    "drillConfigs": null,
    "hierarchyId": null,
    "allowedPivotHierarchies": null,
    "allowMultiAxis": false,
    "allowCommonFilter": true,
    "limit": 10,
    "refreshIntervalSeconds": null
  }
}
```

Response **200**: uuid

```json
"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
```

Notes: Wrapped {"widget":{...}}.

### deleteWidget — `DELETE /dashboard/widgets/{id}`

Route: `id` (uuid)

Response **200**: { isDeleted:bool }

```json
{
  "isDeleted": true
}
```

### getWidgetData — `POST /dashboard/widgets/{id}/data`

Route: `id` (uuid)

Body: **WidgetDataRequest (optional, may be empty/null)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `runtimeFilters` | WidgetFilter[]\|null | no | [{field:string, operator:string, value:string}]; operators: = != > >= < <= contains startswith "not contains" in isnull isnotnull. |
| `page` | int | no | 1-based, default 1. |
| `pageSize` | int | no | 0 = all (default). |
| `preview` | bool | no | Builder sample mode, default false. |

```json
{
  "runtimeFilters": [
    {
      "field": "Region",
      "operator": "=",
      "value": "GCC"
    }
  ],
  "page": 1,
  "pageSize": 0,
  "preview": false
}
```

Response **200**: UniversalDataset { rawRows:object[], xyPayload\|slicePayload\|seriesPayload\|scatterPayload\|radarPayload\|heatmapPayload\|treePayload\|sankeyPayload\|ohlcPayload\|geoPayload (one set by dataShape, others null), metadata:{dataShape:int, totalRows, executionMs, drillLevel, drillContext:[{level,label,value,...}], pageNumber, pageSize, totalPages, columnTotals, refreshIntervalSeconds, limitApplied, effectiveLimit, valueIsPercent, drillMode:int, crossHierarchyContext}, metricMeta:{metricCode,displayName,kpiValue,kpiFormatted,ragStatus,targetValue,targetLabel}\|null }

```json
{
  "rawRows": [],
  "xyPayload": {
    "...": "chart payload per dataShape"
  },
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

Notes: Needs dashboard View + dataset Use; row rule and hidden columns applied. Hidden column in config = 403.

### drillDownWidget — `POST /dashboard/widgets/{id}/drilldown`

Route: `id` (uuid)

Body: **DrillDownRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `clickedValue` | string | yes | Label clicked at this level. |
| `drillStack` | DrillBreadcrumb[] | yes | All previous clicks: [{level:int,label:string,value:string}]. |
| `page` | int\|null | no | TABLE widgets. |
| `pageSize` | int\|null | no | TABLE widgets. |

```json
{
  "clickedValue": "GCC",
  "drillStack": [],
  "page": null,
  "pageSize": null
}
```

Response **200**: UniversalDataset

```json
{
  "rawRows": [],
  "xyPayload": {
    "...": "chart payload per dataShape"
  },
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

### getWidgetDrillableFields — `GET /dashboard/widgets/{id}/drillable-fields`

Route: `id` (uuid)

Response **200**: DrillableFieldDto[] { name, alias, dataType, isNumeric }

```json
[
  {
    "name": "Country",
    "alias": "Country",
    "dataType": "String",
    "isNumeric": false
  }
]
```

### getWidgetHierarchyFieldMap — `GET /dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map`

Route: `id` (uuid), `hierarchyId` (uuid)

Response **200**: HierarchyFieldMapDto { widgetId, hierarchyId, hierarchyName, levels:[{levelId, level, displayName, dimensionColumn, resolvedFieldName, isResolved, source}], candidateFields:DrillableFieldDto[] }

```json
{
  "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
  "hierarchyId": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "hierarchyName": "Location",
  "levels": [
    {
      "levelId": "0b1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e",
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "resolvedFieldName": "Region",
      "isResolved": true,
      "source": "Dataset"
    }
  ],
  "candidateFields": []
}
```

### crossDrillDownWidget — `POST /dashboard/widgets/{id}/crossdrilldown`

Route: `id` (uuid)

Body: **CrossHierarchyDrillRequest**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `drillMode` | enum DrillMode (int) | yes |  SingleHierarchy=0, Pivot=1, MultiAxis=2 |
| `drillState` | WidgetDrillStateDto | yes |  |
| `drillState.datasetId` | uuid | yes |  |
| `drillState.activeHierarchyId` | uuid | yes |  |
| `drillState.activeDrillLevel` | int | yes |  |
| `drillState.activeDrillPath` | string[] | no |  |
| `drillState.frozenHierarchies` | object[] | no | [{hierarchyId, hierarchyName, filters:[{param:"@Region", value:"GCC"}]}] |
| `drillState.secondaryHierarchyId` | uuid\|null | no |  |
| `drillState.secondaryDrillLevel` | int | no |  |
| `drillState.dashboardFilters` | map<string,string> | no | Legacy >= filters. |
| `drillState.dashboardWidgetFilters` | object[] | no | [{field, operator, value}] |

```json
{
  "drillMode": 0,
  "drillState": {
    "datasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "activeHierarchyId": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
    "activeDrillLevel": 1,
    "activeDrillPath": [
      "GCC"
    ],
    "frozenHierarchies": [],
    "secondaryHierarchyId": null,
    "secondaryDrillLevel": 0,
    "dashboardFilters": {},
    "dashboardWidgetFilters": []
  }
}
```

Response **200**: UniversalDataset (metadata.crossHierarchyContext set)

```json
{
  "rawRows": [],
  "xyPayload": {
    "...": "chart payload per dataShape"
  },
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

## Export

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `createExport` | POST | `/dashboard/{id}/exports` | Viewer | yes | 202 |
| `listMyExports` | GET | `/dashboard/exports` | Viewer | yes | 200 |
| `getExport` | GET | `/dashboard/exports/{jobId}` | Viewer | yes | 200 |
| `downloadExport` | GET | `/dashboard/exports/{jobId}/download` | Viewer | yes | 200 file |
| `dismissExport` | DELETE | `/dashboard/exports/{jobId}` | Viewer | yes | 204 |

### createExport — `POST /dashboard/{id}/exports`

Route: `id` (uuid)

Body: **CreateDashboardExportDto**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `format` | enum DashboardExportFormat (int) | no | Default Excel (0). Excel=0, Pdf=1, Png=2 |
| `fullDashboard` | bool | no |  |
| `widgetIds` | uuid[]\|null | no | Subset when fullDashboard=false. |
| `runtimeFilters` | WidgetFilter[]\|null | no | [{field,operator,value}] |
| `widgetFilters` | map<uuid,WidgetFilter[]>\|null | no | Per-widget filters. |
| `filterSummary` | object[]\|null | no | [{label,value}] printed on the export. |
| `excel` | object\|null | no | {embedCharts:bool=true, rowLimitPerSheet:int\|null (>0)} |
| `pdf` | object\|null | no | {paperSize:"A4"\|"A3"\|"Letter"\|"Legal", orientation:"Portrait"\|"Landscape"} |
| `png` | object\|null | no | {scale:1\|2, transparentBackground:bool} |
| `widgetImages` | object[]\|null | no | [{widgetId, imageBase64}] unique widgetId; chart images rendered by the client. |
| `language` | string\|null | no |  |

```json
{
  "format": 1,
  "fullDashboard": true,
  "widgetIds": null,
  "runtimeFilters": [],
  "widgetFilters": null,
  "filterSummary": [
    {
      "label": "Region",
      "value": "GCC"
    }
  ],
  "excel": null,
  "pdf": {
    "paperSize": "A4",
    "orientation": "Landscape"
  },
  "png": null,
  "widgetImages": null,
  "language": "en-US"
}
```

Response **202**: DashboardExportJobDto { id, dashboardId, dashboardName, format:int, status:int, progressCurrent, progressTotal, progressMessage, fileName, fileSizeBytes, requestedAt, completedAt, expiresAt, isTruncated, truncations:[{widgetId,widgetTitle,returnedRows,actualRows}], errorMessage }; Location header

```json
{
  "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "dashboardName": "Sales overview",
  "format": 0,
  "status": 0,
  "progressCurrent": 0,
  "progressTotal": 1,
  "progressMessage": null,
  "fileName": null,
  "fileSizeBytes": null,
  "requestedAt": "2026-11-19T09:00:00+00:00",
  "completedAt": null,
  "expiresAt": null,
  "isTruncated": false,
  "truncations": [],
  "errorMessage": null
}
```

Notes: 202 Accepted. Licence feature Export required. Needs Export grant on the dashboard. Poll getExport until status=2 (Completed) or 3..6.

### listMyExports — `GET /dashboard/exports`

Response **200**: DashboardExportJobDto[]

```json
[
  {
    "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "dashboardName": "Sales overview",
    "format": 0,
    "status": 0,
    "progressCurrent": 0,
    "progressTotal": 1,
    "progressMessage": null,
    "fileName": null,
    "fileSizeBytes": null,
    "requestedAt": "2026-11-19T09:00:00+00:00",
    "completedAt": null,
    "expiresAt": null,
    "isTruncated": false,
    "truncations": [],
    "errorMessage": null
  }
]
```

### getExport — `GET /dashboard/exports/{jobId}`

Route: `jobId` (uuid)

Response **200**: DashboardExportJobDto

```json
{
  "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "dashboardName": "Sales overview",
  "format": 0,
  "status": 2,
  "progressCurrent": 1,
  "progressTotal": 1,
  "progressMessage": null,
  "fileName": "Sales overview.pdf",
  "fileSizeBytes": 48211,
  "requestedAt": "2026-11-19T09:00:00+00:00",
  "completedAt": "2026-11-19T09:00:05+00:00",
  "expiresAt": "2026-11-20T09:00:05+00:00",
  "isTruncated": false,
  "truncations": [],
  "errorMessage": null
}
```

### downloadExport — `GET /dashboard/exports/{jobId}/download`

Route: `jobId` (uuid)

Response **200**: binary file (Content-Type by format, Content-Disposition attachment; filename=...)

Notes: xlsx / pdf / png bytes. Read as stream/bytes; keep Content-Disposition filename.

### dismissExport — `DELETE /dashboard/exports/{jobId}`

Route: `jobId` (uuid)

Response **204**: empty

Notes: Removes a finished job from the tray.

## Access

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `getPrincipalAccess` | GET | `/dashboard-access/{principalType}/{principalId}` | DatasetAdmin | yes | 200 |
| `savePrincipalAccess` | PUT | `/dashboard-access/{principalType}/{principalId}` | DatasetAdmin | yes | 200 |
| `getDatasetAccess` | GET | `/dashboard-datasets/{id}/access` | Viewer | yes | 200 |
| `saveDatasetAccess` | PUT | `/dashboard-datasets/{id}/access` | DatasetAdmin | yes | 200 |

### getPrincipalAccess — `GET /dashboard-access/{principalType}/{principalId}`

Route: `principalType` (enum PrincipalType: "User"|"Role" (or 0|1)), `principalId` (string (role name or product user id; URL-encode))

Response **200**: PrincipalAccessDto { dashboards:[{dashboardId, name, grant, isOwner, canGrant}], datasets:[{datasetDefinitionId, name, level:int, rowRuleColumn, rowRuleAttribute, hiddenColumns:string[], canManage}] }

```json
{
  "dashboards": [
    {
      "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "name": "Sales overview",
      "grant": "100000",
      "isOwner": true,
      "canGrant": true
    }
  ],
  "datasets": [
    {
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "name": "Sales orders",
      "level": 0,
      "rowRuleColumn": null,
      "rowRuleAttribute": null,
      "hiddenColumns": [],
      "canManage": true
    }
  ]
}
```

Notes: Every dashboard and dataset grant of one product role or user.

### savePrincipalAccess — `PUT /dashboard-access/{principalType}/{principalId}`

Route: `principalType` (enum PrincipalType: "User"|"Role" (or 0|1)), `principalId` (string (role name or product user id; URL-encode))

Body: **SavePrincipalAccessCommand**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `principalType` | enum PrincipalType (int) | no | Ignored; taken from the route. User=0, Role=1 |
| `principalId` | string | no | Ignored; taken from the route. |
| `dashboards` | DashboardPermissionEntry[] | yes | FULL replacement list of dashboard grants for this principal. Unique dashboardId. |
| `dashboards[].dashboardId` | uuid | yes |  |
| `dashboards[].grant` | string | yes | Dashboard grant string: exactly 6 chars of 0/1, one per DashboardGrant position: [0]=View [1]=Edit [2]=Delete [3]=Share [4]=Export [5]=Clone. "100000" = view only, "111111" = everything. Pattern ^[01]{6}$. |
| `datasets` | PrincipalDatasetGrantEntry[] | yes | FULL replacement list of dataset grants. Unique datasetDefinitionId. |
| `datasets[].datasetDefinitionId` | uuid | yes |  |
| `datasets[].level` | enum DatasetAccessLevel (int) | yes |  Use=0, Manage=1, Owner=2 |
| `datasets[].rowRuleColumn` | string\|null | no |  |
| `datasets[].rowRuleAttribute` | string\|null | no | Required when rowRuleColumn set. |
| `datasets[].hiddenColumns` | string[]\|null | no |  |

```json
{
  "principalType": 1,
  "principalId": "SALES_MANAGER",
  "dashboards": [
    {
      "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "grant": "100000"
    }
  ],
  "datasets": [
    {
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "level": 0,
      "rowRuleColumn": null,
      "rowRuleAttribute": null,
      "hiddenColumns": []
    }
  ]
}
```

Response **200**: bool

```json
true
```

Notes: REPLACES all grants of the principal (omitted dashboards/datasets are revoked). Changed dashboard grants need dashboard owner (or TenantAdmin); changed dataset grants need Manage. Row rule needs licence RowSecurity.

### getDatasetAccess — `GET /dashboard-datasets/{id}/access`

Route: `id` (uuid)

Response **200**: DatasetAccessGrantDto[] { principalType:int, principalId (product id), level:int, rowRuleColumn, rowRuleAttribute, hiddenColumns }

```json
[
  {
    "principalType": 1,
    "principalId": "SALES_MANAGER",
    "level": 0,
    "rowRuleColumn": "BranchId",
    "rowRuleAttribute": "branchIds",
    "hiddenColumns": [
      "Cost"
    ]
  }
]
```

Notes: Handler needs dataset Manage (route capability is Viewer since GET).

### saveDatasetAccess — `PUT /dashboard-datasets/{id}/access`

Route: `id` (uuid)

Body: **DatasetAccessGrantDto[] (JSON array)**

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `[].principalType` | enum PrincipalType (int) | yes |  User=0, Role=1 |
| `[].principalId` | string | yes | Role: product role name (as sent in token user.roles). User: product user id (as sent in token user.id) — mapped server-side. |
| `[].level` | enum DatasetAccessLevel (int) | yes |  Use=0, Manage=1, Owner=2 |
| `[].rowRuleColumn` | string\|null | no | Dataset field to filter rows on (row security, licence feature RowSecurity). |
| `[].rowRuleAttribute` | string\|null | no | Token attribute whose values the column must match (required when rowRuleColumn set). |
| `[].hiddenColumns` | string[]\|null | no | Field names hidden from this principal. |

```json
[
  {
    "principalType": 1,
    "principalId": "SALES_MANAGER",
    "level": 0,
    "rowRuleColumn": "BranchId",
    "rowRuleAttribute": "branchIds",
    "hiddenColumns": [
      "Cost"
    ]
  },
  {
    "principalType": 0,
    "principalId": "u-42",
    "level": 1,
    "rowRuleColumn": null,
    "rowRuleAttribute": null,
    "hiddenColumns": []
  }
]
```

Response **200**: bool

```json
true
```

Notes: REPLACES every grant of the dataset. Needs Manage. rowRuleColumn must be a dataset field. Row rule needs licence RowSecurity.

## Hub/lists

| Method name | HTTP | Path | Capability | Module hdr | Success |
| --- | --- | --- | --- | --- | --- |
| `listPublishedDashboards` | GET | `/dashboard` | Viewer | yes | 200 |
| `getInsightHub` | GET | `/dashboard/hub` | Viewer | yes | 200 |
| `listAllDashboards` | GET | `/dashboard/all` | Viewer | yes | 200 |
| `listActiveDashboards` | GET | `/dashboard/active` | Viewer | yes | 200 |
| `getDashboardsByIds` | GET | `/dashboard/ids` | Viewer | yes | 200 |

### listPublishedDashboards — `GET /dashboard`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `moduleCode` | string | no | Narrow to one module (GLOBAL also matches global ones). |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:Dashboard entity { id, code, moduleCode, name, description, ownerId (Dashboard user GUID), isShared, isDefault, isAutoSaveEnabled, tags, isDeleted, status:int, isSystemSeed, parentDashboardId, publishState:int (0 Draft,1 Published), currentVersion, publishedVersion, canEdit, canDelete, canClone, isOwner, widgetCount, createdDate, updatedDate, ... }[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 1,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": false,
      "canDelete": false,
      "canClone": false,
      "isOwner": false,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

Notes: Published + Active only, and only dashboards the user owns or has ANY permission row on (user id or one of the token roles). Also restricted by the X-Dashboard-Module scope (+ GLOBAL).

### getInsightHub — `GET /dashboard/hub`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `moduleCode` | string | yes | REQUIRED (400 if missing). Send the same code in X-Dashboard-Module. |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:Dashboard entity { id, code, moduleCode, name, description, ownerId (Dashboard user GUID), isShared, isDefault, isAutoSaveEnabled, tags, isDeleted, status:int, isSystemSeed, parentDashboardId, publishState:int (0 Draft,1 Published), currentVersion, publishedVersion, canEdit, canDelete, canClone, isOwner, widgetCount, createdDate, updatedDate, ... }[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 1,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": false,
      "canDelete": false,
      "canClone": false,
      "isOwner": false,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

Notes: Published GLOBAL dashboards plus those of moduleCode, same access rule as listPublishedDashboards.

### listAllDashboards — `GET /dashboard/all`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `$top` | int | no | Page size. DEFAULT 10 when omitted. 0 = repository-dependent (often all rows); send an explicit size. |
| `$skip` | int | no | Rows to skip (default 0). |
| `$orderby` | string | no | OData order, e.g. "CreatedDate desc" (default "CreatedDate desc"). Property names are the entity names (PascalCase). |
| `$filter` | string | no | OData filter, e.g. contains(tolower(name),'sales'). |
| `$jsonFilter` | string | no | Alternative JSON filter of the shared OSOS pagination layer (rarely needed). |
| `$count` | bool | no | Accepted for compatibility but ignored by the server: count is always returned. |

Response **200**: { count:int, items:Dashboard entity { id, code, moduleCode, name, description, ownerId (Dashboard user GUID), isShared, isDefault, isAutoSaveEnabled, tags, isDeleted, status:int, isSystemSeed, parentDashboardId, publishState:int (0 Draft,1 Published), currentVersion, publishedVersion, canEdit, canDelete, canClone, isOwner, widgetCount, createdDate, updatedDate, ... }[], favoriteIds:uuid[], columns:object\|null }

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 0,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": true,
      "canDelete": true,
      "canClone": true,
      "isOwner": true,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

Notes: Drafts included (builder list), same owner/permission visibility rule.

### listActiveDashboards — `GET /dashboard/active`

Response **200**: ActiveDashboardDto[] { id, code, name, moduleCode, publishState:int, status:int, isOwner }

```json
[
  {
    "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "code": "SALES_OVERVIEW",
    "name": "Sales overview",
    "moduleCode": "SALES",
    "publishState": 1,
    "status": 0,
    "isOwner": true
  }
]
```

Notes: Unpaged.

### getDashboardsByIds — `GET /dashboard/ids`

| Query | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid[] | yes | Repeat the key: ?id=a&id=b |

Response **200**: ActiveDashboardDto[]

```json
[
  {
    "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "code": "SALES_OVERVIEW",
    "name": "Sales overview",
    "moduleCode": "SALES",
    "publishState": 1,
    "status": 0,
    "isOwner": true
  }
]
```

## End-to-end flow

Actors (all tokens come from the product back end, `POST /token`):

| Token | `user.id` | `user.roles` | `user.capabilities` |
| --- | --- | --- | --- |
| **admin** | `u-1` | `["ADMIN"]` | `["TenantAdmin"]` |
| **manager** (has the role) | `u-17` | `["SALES_MANAGER"]` | `["Viewer"]` (or omit) |
| **rep42** (single user grant) | `u-42` | `["SALES_REP"]` | `["Viewer"]` |
| **outsider** (no grant) | `u-99` | `["WAREHOUSE"]` | `["Viewer"]` |

### How roles and users come from the token

- `user.id` (product user id) is stored in the Dashboard's own `ExternalUsers` table and mapped to a Dashboard GUID. The JWT carries it as `sub` / `user_id` (Dashboard GUID) and `ext_user_id` (product id). `GET /me/capabilities` returns that GUID as `userId`; `ownerId` / `createdBy` on dashboards and datasets are that GUID.
- `user.roles` become `role` claims. Every access check (`DashboardService.HasAccessAsync`, list visibility, `GrantDatasetAccessPolicy`) reads the roles **from the current token**, so a role grant takes effect on the user's next token; nothing about role membership is stored in the Dashboard.
- Grants store `principalType` + `principalId`: **Role** → the role name exactly as sent in `user.roles` (case-sensitive, unchanged); **User** → on the Access, dataset-access and share endpoints you send the **product user id** (`u-42`); the server maps it to the Dashboard GUID on the way in and back to `u-42` on the way out (`IExternalPrincipalIds`). (Exception: data-source permissions and `getDashboard().permissions` are not mapped — they use the GUID.)
- A user sees a dashboard when he owns it, or a permission row exists for his user id or any of his token roles. Opening it needs the View bit (`grant[0]=='1'`); every widget additionally needs dataset **Use** for that user/role (the creator of a dataset always has full access).

### Step 1 — admin creates the data source

`POST /data-sources` (Bearer admin, `X-Dashboard-Module: SALES`)

```json
{ "name": "Sales DB", "type": 0, "host": "db.acme.local", "port": 5432, "database": "sales",
  "username": "report_reader", "password": "s3cret", "sslMode": 0, "commandTimeoutSeconds": 300, "rowLimit": 100000 }
```
→ `200 "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6"` (= `DS_ID`)

### Step 2 — test it

`POST /data-sources/{DS_ID}/test` (no body) → `200 {"success":true,"message":"Connected","serverVersion":"PostgreSQL 16.2","elapsedMs":98}`
(Optional before saving: `POST /data-sources/test` with the same body as step 1. Optional browsing: `GET /data-sources/{DS_ID}/objects`, `GET /data-sources/{DS_ID}/columns?schema=public&name=orders`, `POST /data-source-queries/{DS_ID}/preview` `{"sqlQuery":"SELECT ...","design":null,"parameters":[]}`.)

### Step 3 — create the dataset on it

`POST /dashboard-datasets/save`

```json
{ "id": null, "code": "SALES_ORDERS", "name": "Sales orders", "description": "Order lines", "moduleScope": "SALES",
  "dataSourceType": 1, "sourceDatasetId": null, "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", order_date AS \"OrderDate\", amount AS \"Amount\" FROM orders",
  "isActive": true,
  "fields": [
    { "id": null, "fieldName": "Region", "displayName": "Region", "dataType": "String", "usageType": "Dimension", "xAxis": true, "yAxis": false, "zAxis": false, "allowedOperators": ["=","!=","in"] },
    { "id": null, "fieldName": "OrderDate", "displayName": "Order date", "dataType": "Date", "usageType": "Dimension", "xAxis": true, "yAxis": false, "zAxis": false, "allowedOperators": ["=",">=","<="] },
    { "id": null, "fieldName": "Amount", "displayName": "Amount", "dataType": "Number", "usageType": "Metric", "xAxis": false, "yAxis": true, "zAxis": false, "allowedOperators": ["=",">","<"] }
  ],
  "status": 0, "dbProvider": null, "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6", "queryDesignJson": null, "parameters": [] }
```
→ `200 "2b7e4c1a-..."` (= `DATASET_ID`). Admin (creator) owns it.

### Step 4 — create a filter

`POST /dashboard-filters`

```json
{ "code": "REGION", "name": "Region", "displayName": "Region", "description": null, "moduleScope": "SALES",
  "valueType": 4, "filterBehavior": "multiselect", "defaultStringValue": null, "defaultNumberValue": null,
  "defaultBoolValue": null, "defaultDropdownValue": null, "dropdownDatasetId": "<DATASET_ID>", "dropdownSqlQuery": null,
  "dateDefaultMode": 0, "dateRelativePreset": null, "dateOffsetExpression": null, "dateCustomFrom": null, "dateCustomTo": null,
  "status": 0, "renderMode": null, "quickPresetsJson": null, "defaultPreset": null,
  "dateCustomFromAnchor": null, "dateCustomToAnchor": null, "dropdownValueField": "Region", "dropdownLabelField": "Region" }
```
→ `201 "<FILTER_ID>"`

### Step 5 — create the dashboard

`POST /dashboard`

```json
{ "code": "SALES_OVERVIEW", "name": "Sales overview", "description": "Monthly sales", "moduleCode": "SALES",
  "isShared": false, "isDefault": false, "tags": "sales", "status": 0 }
```
→ `201 "<DASH_ID>"` (Draft, owner = admin)

### Step 6 — add a widget using the dataset (+ layout + filter bar)

`POST /dashboard/widgets`

```json
{ "widget": { "dashboardId": "<DASH_ID>", "title": "Sales by region", "chartTemplateCode": "BAR_VERTICAL", "widgetMode": 0,
  "queryId": null, "datasetDefinitionId": "<DATASET_ID>",
  "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
  "widgetFormatJson": null, "metricId": null, "dimensionField": null, "drillDownEnabled": false, "drillConfigs": null,
  "hierarchyId": null, "allowedPivotHierarchies": null, "allowMultiAxis": false, "allowCommonFilter": true, "limit": 10, "refreshIntervalSeconds": null } }
```
→ `201 "<WIDGET_ID>"`

`PUT /dashboard/{DASH_ID}/layout` `{"dashboardId":"<DASH_ID>","layoutData":"[{\"widgetId\":\"<WIDGET_ID>\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]","gridColumns":12,"rowHeightPx":100,"version":1}` → `200 {}`
(`version` = current `layout.version` from `GET /dashboard/{DASH_ID}?editMode=true`.)

`PUT /dashboard/{DASH_ID}/assigned-filters` `[{"filterDefinitionId":"<FILTER_ID>","displayOrder":0,"defaultValueOverrideJson":null}]` → `200 true`

(Alternative: one call `PUT /dashboard/{DASH_ID}/save` with widgets + layout + filters.)

### Step 7 — publish

`POST /dashboard/{DASH_ID}/publish` `{"dashboardId":"<DASH_ID>","changeNote":"First release"}` → `200 {"versionNumber":1,"versionId":"..."}`

### Step 8 — grant to a role (role-based)

`PUT /dashboard-access/Role/SALES_MANAGER`

```json
{ "dashboards": [ { "dashboardId": "<DASH_ID>", "grant": "100000" } ],
  "datasets":   [ { "datasetDefinitionId": "<DATASET_ID>", "level": 0, "rowRuleColumn": null, "rowRuleAttribute": null, "hiddenColumns": [] } ] }
```
→ `200 true`. This **replaces** all grants of `SALES_MANAGER`: read them first with `GET /dashboard-access/Role/SALES_MANAGER` and send the full list.

Equivalent per-object calls: `POST /dashboard/{DASH_ID}/share` `{"shares":[{"principalType":1,"principalId":"SALES_MANAGER","grant":"100000"}]}` (owner only) and `PUT /dashboard-datasets/{DATASET_ID}/access` with the full grant list of the dataset.

### Step 9 — grant to a single user (user-based)

`PUT /dashboard-access/User/u-42`

```json
{ "dashboards": [ { "dashboardId": "<DASH_ID>", "grant": "100010" } ],
  "datasets":   [ { "datasetDefinitionId": "<DATASET_ID>", "level": 0, "rowRuleColumn": "Region", "rowRuleAttribute": "regions", "hiddenColumns": [] } ] }
```
→ `200 true`. `u-42` is the product user id (same as `user.id` in his token); the server maps it. The row rule limits his rows to `Region IN (token user.attributes.regions)`; his token must then carry `"attributes":{"regions":["GCC"]}`.

### Step 10 — who sees it

Each viewer calls with his own token and `X-Dashboard-Module: SALES`:

- `GET /dashboard/hub?moduleCode=SALES` (or `GET /dashboard?moduleCode=SALES`)
  - **manager** (`roles:["SALES_MANAGER"]`) → `items` contains `Sales overview` (role permission row matches a token role).
  - **rep42** (`id:"u-42"`) → contains it (user permission row matches his mapped id).
  - **outsider** → `{"count":0,"items":[],...}`.
- `GET /dashboard/{DASH_ID}?editMode=false` → manager / rep42: `200` detail; outsider: `403 "You do not have View permission on this dashboard."`
- `POST /dashboard/widgets/data` `[{"widgetId":"<WIDGET_ID>","runtimeFilters":[],"page":1,"pageSize":0,"preview":false}]` → manager: all rows; rep42: only `Region` in his `regions` attribute; a user with dashboard View but no dataset Use gets `status:403` for that widget.

Revoke: send the principal's list without the item (`PUT /dashboard-access/...`), or `DELETE /dashboard/{DASH_ID}/share` with body `{"principalType":1,"principalId":"SALES_MANAGER"}`.

## Ambiguities and gotchas found in the code

1. **Capabilities are not hierarchical.** `Has()` only accepts the exact capability or `TenantAdmin`. The README token example `"capabilities":["Builder"]` would make every GET fail (GET needs `Viewer`). Send `["Viewer","Builder"]` etc.
2. **Filter writes need `Builder`, not `DatasetAdmin`.** `DashboardCapabilityRules` does not list `/dashboard-filters` among the DatasetAdmin areas; the README says DatasetAdmin manages filters.
3. **GET routes that need dataset Manage pass the route check with `Viewer`** (`detectDatasetFields`, `getDatasetAccess`); the handler then refuses without Manage (403).
4. **`$count`** is sent by the FE but ignored; `count` is always returned. The list body is `{count, items, favoriteIds, columns}`, not just `{items, count}`. **`$top` defaults to 10**; `$top=0` behaviour depends on the repository overload (some return all, some none) — send an explicit size.
5. **README documents `GET /dashboard/semantic/hierarchies/validator/name/{name}`** but no such route is mapped in `EmbedHierarchyEndpoints` (it would 404/405). Not included.
6. **Published list visibility ignores the View bit.** `listPublishedDashboards` / `getInsightHub` / `listAllDashboards` show a dashboard for ANY permission row of the user or role (even `"000000"`); opening it (`getDashboard`) does check View.
7. **Data-source permissions and `getDashboard().permissions` are not id-mapped**: User principal ids there are Dashboard GUIDs (`/me/capabilities.userId`), unlike Access/share/dataset-access endpoints which take product user ids.
8. **Share grant string is not validated** on `shareDashboard` (only `savePrincipalAccess` enforces `^[01]{6}$`); a short string just denies the missing bits.
9. **`unshareDashboard` is a DELETE with a JSON body.** Some Java/PHP HTTP stacks drop DELETE bodies — the client must force it.
10. **`createDataSource` returns 200** (other creates return 201); `deleteHierarchy`, alias/unlink, `deleteDataSource`, `saveDataSourcePermissions`, `dismissExport` return **204**; `createExport` returns **202**.
11. **Field type encoding differs**: `saveNewDataset`/`saveExistingDataset` take `dataType`/`usageType` as strings (`"Number"`, `"Metric"`, `"JSON"`), `addDatasetField`/`updateDatasetField` take them as int enums (`FieldDataType`, `FieldUsageType`) plus `allowedOperatorsJson` as a JSON string.
12. **Metric `queryId` is a non-nullable GUID** but must be the empty GUID on embed (`datasetDefinitionId` is the real source and is required).
13. **`moduleCode` / `moduleScope` / `module` in bodies vs `X-Dashboard-Module`**: new dashboards, metrics and non-GLOBAL hierarchies are stamped with the header module, overriding the body value. `getInsightHub?moduleCode=X` is additionally limited by the header module, so send the same code in both.
14. **Licence `MaxDashboards` check looks for a `/clone` suffix** that does not exist; `cloneDashboard` (`POST /dashboard/child`) is therefore not counted against the limit.
15. **Enum route binding**: `/dashboard-access/{principalType}/...` accepts `User`/`Role` (FE sends these) or `0`/`1`; exact casing `User`/`Role` is the safe choice.
16. **`saveExistingDataset` refuses edits while widgets use the dataset** (`EnsureNotUsedByWidgetsAsync`), and `saveNewDataset` / `saveExistingDataset` are the same handler (id in body decides).
17. `requiredDatasets` (`POST /dashboard/required-datasets`) only reports legacy OSOS query ids — of little use on embed.
18. `limits` in `/config` is the licence `DashboardLicenceLimits` record; only `maxUsers` and `maxDashboards` were confirmed in the code read.

## Not covered (not part of the REST embed surface)

- SignalR hub `{base}/dashboard/hubs/exports` (method `exportJobUpdated`, token via `?access_token=`), mapped by `EmbedExportEndpoints` — not a REST endpoint; clients can poll `getExport` instead.
- Management API `/api/v1/manage/*` (`X-Dashboard-Api-Key`), embed page/SDK static files, health endpoints.
