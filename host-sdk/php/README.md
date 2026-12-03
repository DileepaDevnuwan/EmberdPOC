# osos/dashboard-host 1.2.0

Connects your PHP back end to the self-hosted **OSOS Dashboard service** (Dashboard.Web).

The OSOS Dashboard screens run in your users' browser, but the browser **never** calls the Dashboard service. Every screen call goes:

```
browser  ──(your session)──►  your PHP back end  ──(Bearer Dashboard token)──►  Dashboard.Web /api/v1/embed/*
                              (this package)      ──(client id + secret)──────►  Dashboard.Web /api/v1/embed/token
```

This package is the middle box. It:

- gets a Dashboard token for the signed-in user (client id + secret + your tenant id + the user's roles and capabilities), caches it per tenant and user, and renews it 60 seconds before it expires;
- forwards the call with the token, drops the cached token and retries once when Dashboard.Web answers 401;
- returns Dashboard.Web's status, body, `Content-Type` and `Content-Disposition` unchanged (exports are binary safe);
- never forwards the browser's `Authorization` or `Cookie` headers, never returns or logs the client secret, and never lets the browser call the token endpoint.

Requirements: PHP 8.1+, `ext-curl`, `ext-json`. The core has no framework dependency. Laravel 10, 11 and 12 are supported through auto-discovery.

## 1. Install

OSOS gives you: the Dashboard service URL, a client id and a client secret.

### 1.1 Add the repository

Our Nexus has no Composer repository yet, so pick one of these.

**A. Git repository (`vcs`)**: when OSOS gives you read access to the package's Git repository.

```json
{
    "repositories": [
        { "type": "vcs", "url": "<Git URL that OSOS gives you>" }
    ],
    "require": { "osos/dashboard-host": "^1.1" }
}
```

**B. Local folder (`path`)**: when you copy the package folder into your repository (for example `packages/osos-dashboard-host`).

```json
{
    "repositories": [
        { "type": "path", "url": "packages/osos-dashboard-host", "options": { "symlink": false } }
    ],
    "require": { "osos/dashboard-host": "^1.1" }
}
```

**C. Zip file (`artifact`)**: when OSOS sends you `osos-dashboard-host-1.2.0.zip`. Put the zip in a folder (for example `artifacts/`) and point Composer at the folder.

```json
{
    "repositories": [
        { "type": "artifact", "url": "artifacts/" }
    ],
    "require": { "osos/dashboard-host": "^1.1" }
}
```

OSOS builds the zip with `composer archive --format=zip` from the package folder.

**D. Composer repository (`composer`)**: when DevOps adds a Composer hosted repository to Nexus. Replace `<composer-hosted-repo>` with the repository name DevOps gives you.

```json
{
    "repositories": [
        { "type": "composer", "url": "https://nexus-repo-dev.gears-int.com/repository/<composer-hosted-repo>/" }
    ],
    "require": { "osos/dashboard-host": "^1.1" }
}
```

If the repository needs a login: `composer config http-basic.nexus-repo-dev.gears-int.com <user> <password>` (stored in `auth.json`, keep it out of Git).

### 1.2 Require the package

```bash
composer require osos/dashboard-host
```

Laravel picks up the service provider automatically. To change the defaults, publish the config:

```bash
php artisan vendor:publish --tag=osos-dashboard-config
```

### 1.3 `.env`

```dotenv
OSOS_DASHBOARD_URL=https://osos-dashboard-sis.gears-int.com
OSOS_DASHBOARD_CLIENT_ID=your-client-id
OSOS_DASHBOARD_CLIENT_SECRET=your-client-secret
OSOS_DASHBOARD_ROUTE_PREFIX=osos-dashboard/api/v1/embed
```

Optional:

| Variable | Default | Meaning |
| --- | --- | --- |
| `OSOS_DASHBOARD_PARAMETERS` | none | JSON object sent as `X-Dashboard-Parameters` on every call, for example `{"companyId":"7"}`. Set only on the server; the browser can never send it. |
| `OSOS_DASHBOARD_REFRESH_SECONDS` | `60` | Renew the token this many seconds before `expiresAt`. |
| `OSOS_DASHBOARD_TIMEOUT_SECONDS` | `30` | HTTP timeout to Dashboard.Web. |
| `OSOS_DASHBOARD_CA_BUNDLE` | none | Path to a CA bundle (`cacert.pem`) when PHP's curl has no CA store (common on Windows). |
| `OSOS_DASHBOARD_CACHE_STORE` | default store | Laravel cache store for tokens, for example `redis`. |

The route middleware is `['web', 'auth']`. Change it in `config/osos-dashboard.php` (`route.middleware`), for example to `['api', 'auth:sanctum']`.

## 2. The one class you write

Tell the package who the signed-in user is and which tenant they belong to. Create the class and bind it.

```php
<?php

namespace App\Dashboard;

use Illuminate\Http\Request;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Laravel\DashboardUserResolver;

final class AppDashboardUserResolver implements DashboardUserResolver
{
    public function resolve(Request $request): ?DashboardUser
    {
        $user = $request->user();
        if ($user === null) {
            return null;
        }

        return new DashboardUser(
            id: (string) $user->id,
            email: (string) $user->email,
            fullName: (string) $user->name,
            roles: $user->roles()->pluck('name')->all(),
            capabilities: $user->is_admin ? ['TenantAdmin'] : ['Viewer'],
            tenantId: (string) $user->tenant_id,
        );
    }
}
```

Bind it in `AppServiceProvider::register()`:

```php
$this->app->bind(
    \Osos\DashboardHost\Laravel\DashboardUserResolver::class,
    \App\Dashboard\AppDashboardUserResolver::class,
);
```

or set `'user_resolver' => App\Dashboard\AppDashboardUserResolver::class` in `config/osos-dashboard.php`.

- `null` means "not signed in": the package answers `401` and calls nothing.
- `tenantId` is your tenant id from your tenant table. The Dashboard keeps each tenant's dashboards, datasets and filters apart. It may contain only letters, digits, `.`, `_` and `-`; any other value is answered with `400`.
- `id` and `roles` are what the Dashboard Access page grants to.
- `capabilities`: `Viewer` (default), `Builder`, `DatasetAdmin`, `ConnectionAdmin`, `TenantAdmin`.

That is all the code you write for option B.

## 3. Option B: one generic endpoint (recommended)

The package registers one catch-all route:

```
GET|POST|PUT|PATCH|DELETE  /osos-dashboard/api/v1/embed/{path}
```

It forwards method, path, query string, body, `Content-Type`, `Accept`, `Accept-Language` and `X-Dashboard-Module` to `{OSOS_DASHBOARD_URL}/api/v1/embed/{path}` with the user's token. Nothing else to do.

## 4. Option A: your own endpoints, one by one

Inject `OsosDashboardClient`. It is already bound to the signed-in user (through your resolver).

`OsosDashboardClient` has one typed method for every Dashboard.Web embed endpoint (107 methods, named exactly as in the endpoint catalog). The full list is in [section 10](#10-method-reference).

Conventions:

- Route parameters are `string` arguments, in path order (`getWidgetHierarchyFieldMap($id, $hierarchyId)`).
- Required query parameters are arguments (`getDashboard($id, $editMode)`, `listDrillPaths($dashboardId)`, `compareDashboardVersions($id, $a, $b)`, `listDataSourceColumns($id, $name, $schema)`, `getInsightHub($moduleCode)`, `getDashboardsByIds($ids)`).
- Optional query parameters go in `array $query`. OData lists accept `$top`, `$skip`, `$orderby`, `$filter`, `$jsonFilter`; the client sends `$top=50&$skip=0` unless you set them (Dashboard.Web's own default is 10). List values repeat the key (`['values' => ['a', 'b']]` sends `values=a&values=b`).
- Bodies are arrays. Use the builders in `Osos\DashboardHost\Requests` or your own array of the documented shape. An empty body is sent as `{}`.
- `addWidget` / `updateWidget` wrap the widget as `{"widget": ...}` and `createMetric` / `updateMetric` wrap the metric as `{"metric": ...}`. Pass the bare DTO (an already wrapped body is not wrapped twice).
- `unshareDashboard` sends its body with `DELETE`.
- The last argument `?string $moduleCode` of every module-scoped method is sent as `X-Dashboard-Module`. Set a default once with `$client->withModule('SALES')` or `$connection->client($user, 'SALES')`; an explicit argument wins. `listPublishedDashboards` and `getInsightHub` send their `$moduleCode` both as the query value and as the header.
- `downloadExport()` returns a `DashboardFile`: `status`, `body` (bytes), `contentType`, `fileName` (from `Content-Disposition`), `ok()`, `error()`, `saveTo($path)`.
- Every other method returns a `DashboardResponse`: `status`, `data` (decoded JSON), `ok()`, `items()` and `count()` for lists, and `raw` (status, headers, body).
- `send($method, $path, $body, $moduleCode, $query)` stays available for any call.

```php
use Osos\DashboardHost\OsosDashboardClient;

Route::middleware(['web', 'auth'])->get('/my-api/dashboards/{id}', function (string $id, OsosDashboardClient $client) {
    $result = $client->getDashboard($id, editMode: false, moduleCode: 'SALES');

    return response()->json($result->data, $result->status);
});

Route::middleware(['web', 'auth'])->get('/my-api/dashboards', function (OsosDashboardClient $client) {
    $result = $client->withModule('SALES')->getInsightHub('SALES', ['$top' => 20, '$orderby' => 'name asc']);

    return response()->json(['rows' => $result->items(), 'total' => $result->count()], $result->status);
});
```

Methods from 0.1 keep working with the same arguments: `getModules()` (= `listModules()`), `listDashboards($top, $skip, $filter, $orderBy)` (= `listAllDashboards`), `listHubDashboards($moduleCode, $top, $skip)` (= `getInsightHub`), `listPublishedDashboards($moduleCode, $top, $skip, $filter, $orderBy)`, `listDatasets(...)`, `listFilters($moduleScope, ...)`, `listHierarchies($module, ...)`, `getDashboard($id, $editMode = false)`, `createDashboard($data, $moduleCode)`, `updateDashboard($id, $data, $moduleCode)`, and the `get*` / `delete*` methods. The 0.1 list methods also take `array $query` and `?string $moduleCode` as new trailing arguments.

### Enums and builders

Integer enums of the catalog are PHP backed enums in `Osos\DashboardHost\Enums` (`Status`, `PrincipalType`, `DatasetAccessLevel`, `DataSourceType`, `DatasetDbProvider`, `FieldDataType`, `FieldUsageType`, `FilterValueType`, `DateDefaultMode`, `WidgetMode`, `MetricFormat`, `DrillMode`, `DashboardExportFormat`, `DashboardExportStatus`, `DashboardPublishState`, `ConnectorType`, `DataSourceSslMode`, `DataSourceStatus`, `DataSourcePrincipalType`, `DataShape`, `LimitPolicy`). They are JSON-encoded as their integer, so you may put them straight into a body array. `DashboardGrant` builds and checks the 6-character grant string (`[0]=View [1]=Edit [2]=Delete [3]=Share [4]=Export [5]=Clone`): `DashboardGrant::VIEW_ONLY` (`100000`), `DashboardGrant::of(view: true, export: true)` (`100010`).

| Builder | Builds the body of |
| --- | --- |
| `DataSourceRequest::create()`, `::query()`, `::permission()` | `createDataSource`, `updateDataSource`, `testDataSourceSettings`; `previewDataSourceQuery`, `describeDataSourceQuery`; `saveDataSourcePermissions` items |
| `DatasetRequest::save()`, `::field()`, `::parameter()` | `saveNewDataset` / `saveExistingDataset` (field `dataType` / `usageType` as names, e.g. `"Number"`) |
| `DatasetRequest::fieldDefinition()`, `::previewAs()` | `addDatasetField` / `updateDatasetField` (integer enums, `allowedOperatorsJson`); `previewDatasetAs` |
| `FilterRequest::create()`, `::dropdown()` | `createFilter`, `updateFilter` |
| `DashboardRequest::create()`, `::update()`, `::publish()`, `::rollback()`, `::clone()`, `::layout()`, `::cell()`, `::assignedFilter()` | dashboard create/update, publish, rollback, clone, layout, filter bar |
| `WidgetRequest::raw()`, `::metric()`, `::config()`, `::data()`, `::batchItem()`, `::filter()` | `addWidget` / `updateWidget`, `getWidgetData`, `getWidgetDataBatch` |
| `AccessRequest::principal()`, `::dashboard()`, `::dataset()`, `::datasetGrant()` | `savePrincipalAccess` (role or user), `saveDatasetAccess` |
| `ShareRequest::share()`, `::role()`, `::user()`, `::unshare()` | `shareDashboard`, `unshareDashboard` |
| `ExportRequest::excel()`, `::pdf()`, `::png()` | `createExport` |

Outside a request (jobs, commands), build a client for a given user:

```php
$client = app(\Osos\DashboardHost\DashboardConnection::class)->client($dashboardUser);
```

## 5. Plain PHP (no Laravel)

Copy `public/osos-dashboard.php` into your web root and change the `$_SESSION['user']` part to read your own session. It serves `/osos-dashboard.php/api/v1/embed/{path}` (or any URL containing `/api/v1/embed/` when you route it there with a rewrite rule).

```php
use Osos\DashboardHost\Cache\SessionTokenCache;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\PlainPhpProxy;

require __DIR__ . '/../vendor/autoload.php';
session_start();

$connection = new DashboardConnection(Config::fromEnvironment(), new SessionTokenCache());

PlainPhpProxy::run($connection->proxy(), function (): ?DashboardUser {
    $user = $_SESSION['user'] ?? null;

    return $user === null ? null : new DashboardUser(
        id: (string) $user['id'],
        email: $user['email'],
        fullName: $user['name'],
        roles: $user['roles'],
        capabilities: ['TenantAdmin'],
        tenantId: (string) $user['tenant_id'],
    );
});
```

Option A without Laravel: `$connection->client($dashboardUser)->getDashboard($id)`.

Token cache: `SessionTokenCache` (per PHP session), `InMemoryTokenCache` (per process), or your own class implementing `Osos\DashboardHost\Cache\TokenCache` (Redis, APCu, ...). Laravel uses its cache store.

## 6. Browser side

The OSOS Dashboard elements never call a URL. They fire an `osos-request` event; your page forwards it to the route prefix above.

```html
<meta name="csrf-token" content="{{ csrf_token() }}">
<script src="/osos-dashboard/main.js"></script>
<script>
  const csrf = document.querySelector('meta[name="csrf-token"]').content;

  document.addEventListener('osos-request', e => {
    const { method, path, body, reply, fail } = e.detail;
    fetch('/osos-dashboard/api/v1/embed' + path, {
      method,
      credentials: 'same-origin',
      headers: {
        'Content-Type': 'application/json',
        'X-CSRF-TOKEN': csrf,
        'X-Dashboard-Module': 'SALES',
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
      .then(r => (r.ok ? r.json() : Promise.reject(r)))
      .then(reply, fail);
  });
</script>
```

- With the `web` middleware, Laravel checks CSRF on `POST`, `PUT`, `PATCH` and `DELETE`: send `X-CSRF-TOKEN` as above.
- For exports, read `r.blob()` instead of `r.json()`; the `Content-Disposition` file name is passed through.
- Paths, list endpoints and screen elements: see the `@osos/dashboard` integration guide, sections 5 and 6.

## 7. Errors

| Status | When |
| --- | --- |
| Dashboard.Web's status and body | Any answer from Dashboard.Web, including token errors (`401` wrong client id or secret, `400` bad tenant id or user). |
| `401` | Your resolver returned `null`. |
| `400` | Invalid path (`..`, encoded `/`, the token endpoint) or an invalid tenant id. |
| `405` | Method other than GET, POST, PUT, PATCH, DELETE. |
| `502` | Dashboard.Web could not be reached. |

## 8. How roles and users drive access

The `DashboardUser` your resolver returns becomes the Dashboard token:

| `DashboardUser` | Token | Used for |
| --- | --- | --- |
| `id` | `ext_user_id`, mapped to a Dashboard user GUID (`sub`) | User grants. On the Access, dataset-access and share endpoints you send this product id (`u-alice`); the Dashboard maps it. (`getDashboard()->permissions` and data-source permissions show the GUID instead; `getMyCapabilities()->userId` returns it.) |
| `roles` | one `role` claim each | Role grants match these strings exactly (case-sensitive). Nothing about role membership is stored in the Dashboard: a role change applies with the user's next token. The package caches one token per tenant, user, roles, capabilities and attributes, so a changed role list gets a new token at once. |
| `capabilities` | `Viewer`, `Builder`, `DatasetAdmin`, `ConnectionAdmin`, `TenantAdmin` | Route gates. Not hierarchical: `['Builder']` alone fails every GET; send `['Viewer', 'Builder']`. `TenantAdmin` passes every check. |
| `attributes` | `dash_attr:<name>` claims | Row rules of dataset grants, e.g. `['regions' => ['GCC']]` with a grant `rowRuleColumn: 'Region', rowRuleAttribute: 'regions'`. |
| `tenantId` | tenant | Separate Dashboard data per product tenant. |

A user sees a published dashboard when he owns it, or a permission row exists for his user id or one of his token roles. Opening it needs the View bit; every widget also needs dataset `Use` for that user or role (the dataset creator always has it).

## 9. End-to-end example

Admin builds and publishes a dashboard, grants it to the role `Sales` and to the user `u-alice`; `u-bob` (role `Sales`) and `u-alice` see it, `u-carol` (role `HR`) does not.

```php
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Enums\ConnectorType;
use Osos\DashboardHost\Enums\DashboardExportStatus;
use Osos\DashboardHost\Enums\FieldDataType;
use Osos\DashboardHost\Enums\FieldUsageType;
use Osos\DashboardHost\Enums\PrincipalType;
use Osos\DashboardHost\Requests\AccessRequest;
use Osos\DashboardHost\Requests\DashboardRequest;
use Osos\DashboardHost\Requests\DataSourceRequest;
use Osos\DashboardHost\Requests\DatasetRequest;
use Osos\DashboardHost\Requests\ExportRequest;
use Osos\DashboardHost\Requests\FilterRequest;
use Osos\DashboardHost\Requests\WidgetRequest;

$tenant = 'acme';
$admin = $connection->client(new DashboardUser('admin', roles: ['Admin'], capabilities: ['TenantAdmin'], tenantId: $tenant), 'SALES');

$dataSourceId = $admin->createDataSource(DataSourceRequest::create(
    'Sales DB', ConnectorType::PostgreSql, 'db.acme.local', 5432, 'sales', 'report_reader', $password,
))->data;
$admin->testDataSource($dataSourceId);
$tables = $admin->listDataSourceObjects($dataSourceId)->data;

$sql = 'SELECT region AS "Region", amount AS "Amount" FROM public.orders';
$datasetId = $admin->saveNewDataset(DatasetRequest::save('SALES_ORDERS', 'Sales orders', $dataSourceId, $sql, [
    DatasetRequest::field('Region', FieldDataType::String, FieldUsageType::Dimension),
    DatasetRequest::field('Amount', FieldDataType::Number, FieldUsageType::Metric, allowedOperators: ['=', '>', '<']),
], moduleScope: 'SALES'))->data;

$filterId = $admin->createFilter(FilterRequest::dropdown('REGION', 'Region', $datasetId, 'Region', moduleScope: 'SALES'))->data;

$dashboardId = $admin->createDashboard(DashboardRequest::create('SALES_OVERVIEW', 'Sales overview', 'SALES'))->data;
$widgetId = $admin->addWidget(WidgetRequest::raw(
    $dashboardId, 'Sales by region', 'BAR_VERTICAL', $datasetId, WidgetRequest::config('Region', 'Amount', 'SUM', topN: 10), 10,
))->data;

$version = $admin->getDashboard($dashboardId, true)->data['layout']['version'];
$admin->saveDashboardLayout($dashboardId, DashboardRequest::layout([DashboardRequest::cell($widgetId)], $version));
$admin->saveAssignedFilters($dashboardId, [DashboardRequest::assignedFilter($filterId)]);
$admin->getWidgetData($widgetId, WidgetRequest::data());
$admin->publishDashboard($dashboardId, DashboardRequest::publish('First release'));

$admin->savePrincipalAccess(PrincipalType::Role, 'Sales', AccessRequest::principal(
    [AccessRequest::dashboard($dashboardId)],
    [AccessRequest::dataset($datasetId)],
));
$admin->savePrincipalAccess(PrincipalType::User, 'u-alice', AccessRequest::principal(
    [AccessRequest::dashboard($dashboardId)],
    [AccessRequest::dataset($datasetId)],
));

$bob = $connection->client(new DashboardUser('u-bob', roles: ['Sales'], capabilities: ['Viewer'], tenantId: $tenant), 'SALES');
$bob->getInsightHub('SALES')->items();
$bob->getDashboard($dashboardId)->status;

$carol = $connection->client(new DashboardUser('u-carol', roles: ['HR'], capabilities: ['Viewer'], tenantId: $tenant), 'SALES');
$carol->getDashboard($dashboardId)->status;

$job = $admin->createExport($dashboardId, ExportRequest::excel())->data;
do {
    sleep(1);
    $status = $admin->getExport($job['id'])->data['status'];
} while ($status < DashboardExportStatus::Completed->value);
$file = $admin->downloadExport($job['id']);
$file->saveTo('/tmp/' . $file->fileName);
```

`savePrincipalAccess` replaces every grant of that role or user: read the current list with `getPrincipalAccess()` first and send the full list. The per-object alternatives are `shareDashboard($id, [ShareRequest::role('Sales')])` (owner only) and `saveDatasetAccess($datasetId, [...])` (the full grant list of the dataset). Revoke with `unshareDashboard($id, ShareRequest::unshare(PrincipalType::Role, 'Sales'))`.

### Seed default dashboards into tenants

A seed package is a JSON file with `connections` (each has a `key` and a suggested `code`), `modules` and the dashboards. `importSeedPackage` uploads the file to `POST /api/v1/seed-packages/import` with the configured client id and secret, and creates the default dashboards in each tenant. Every tenant must map every connection key of the package, either to an existing data source `code` of that tenant or to a `new` connection.

```php
$package = SeedPackage::fromFile(__DIR__ . '/seed/hr-overview.json');
$package->connectionKeys();
$package->connectionCodes();
$package->modules();

$result = $admin->importSeedPackage($package, [
    SeedImportRequest::tenant('tenanta', [SeedImportRequest::existing('conn-1', 'HR_DB')]),
    SeedImportRequest::tenant('tenantb', [
        SeedImportRequest::newConnection('conn-1', 'HR_DB', 'HR DB', ConnectorType::MySql, 'db.example.com', 3306, 'hr', 'user', 'secret'),
    ]),
]);
foreach ($result->results as $row) {
    echo $row['tenantId'], ' ', $row['status'], ' ', $row['dashboardId'], PHP_EOL;
}
```

A 400, 401, 403 or 429 answer throws `SeedImportException` (`status`, `errors`, `response`). Runnable sample: `host-samples/php/seed-import.php`.

## 10. Method reference

Paths are relative to `{OSOS_DASHBOARD_URL}/api/v1/embed`. Every method except `requestToken`, `getConfig`, `getMyCapabilities`, `listModules` and `seedModules` takes the trailing `?string $moduleCode` (`X-Dashboard-Module`).

| Area | Method | HTTP | Path | Body |
| --- | --- | --- | --- | --- |
| Config/Session | `requestToken(array $parameters = [])` | POST | `/token` | EmbedTokenRequest |
| Config/Session | `getConfig()` | GET | `/config` | - |
| Config/Session | `getMyCapabilities()` | GET | `/me/capabilities` | - |
| Modules | `listModules()` | GET | `/modules` | - |
| Modules | `seedModules(array $modules)` | PUT | `/modules` | ExternalModuleSeed[] (JSON array) |
| DataSources | `listDataSourceTypes(?string $moduleCode = null)` | GET | `/data-sources/types` | - |
| DataSources | `listDataSources(?string $moduleCode = null)` | GET | `/data-sources` | - |
| DataSources | `getDataSource(string $id, ?string $moduleCode = null)` | GET | `/data-sources/{id}` | - |
| DataSources | `createDataSource(array $dataSource, ?string $moduleCode = null)` | POST | `/data-sources` | SaveDataSourceDto |
| DataSources | `updateDataSource(string $id, array $dataSource, ?string $moduleCode = null)` | PUT | `/data-sources/{id}` | SaveDataSourceDto |
| DataSources | `deleteDataSource(string $id, ?string $moduleCode = null)` | DELETE | `/data-sources/{id}` | - |
| DataSources | `testDataSourceSettings(array $dataSource, ?string $moduleCode = null)` | POST | `/data-sources/test` | SaveDataSourceDto |
| DataSources | `testDataSource(string $id, ?string $moduleCode = null)` | POST | `/data-sources/{id}/test` | - |
| DataSources | `listDataSourceObjects(string $id, ?string $moduleCode = null)` | GET | `/data-sources/{id}/objects` | - |
| DataSources | `listDataSourceColumns(string $id, string $name, ?string $schema = null, ?string $moduleCode = null)` | GET | `/data-sources/{id}/columns` | - |
| DataSources | `listDataSourceRelationships(string $id, ?string $moduleCode = null)` | GET | `/data-sources/{id}/relationships` | - |
| DataSources | `previewDataSourceObject(string $id, array $request, ?string $moduleCode = null)` | POST | `/data-sources/{id}/preview` | DataSourcePreviewRequestDto |
| DataSources | `getDataSourcePermissions(string $id, ?string $moduleCode = null)` | GET | `/data-sources/{id}/permissions` | - |
| DataSources | `saveDataSourcePermissions(string $id, array $permissions, ?string $moduleCode = null)` | PUT | `/data-sources/{id}/permissions` | DataSourcePermissionDto[] (JSON array) |
| DataSources | `renderQueryDesign(string $id, array $request, ?string $moduleCode = null)` | POST | `/data-source-queries/{id}/design/render` | RenderQueryDesignRequest |
| DataSources | `validateQueryFormula(string $id, array $request, ?string $moduleCode = null)` | POST | `/data-source-queries/{id}/design/validate-formula` | ValidateFormulaRequest |
| DataSources | `previewDataSourceQuery(string $id, array $request, ?string $moduleCode = null)` | POST | `/data-source-queries/{id}/preview` | DataSourceQueryRequest |
| DataSources | `describeDataSourceQuery(string $id, array $request, ?string $moduleCode = null)` | POST | `/data-source-queries/{id}/describe` | DataSourceQueryRequest |
| Datasets | `listDatasets(int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard-datasets` | - |
| Datasets | `getDataset(string $id, ?string $moduleCode = null)` | GET | `/dashboard-datasets/{id}` | - |
| Datasets | `createDataset(array $dataset, ?string $moduleCode = null)` | POST | `/dashboard-datasets` | CreateDatasetDefinitionDto |
| Datasets | `updateDataset(string $id, array $dataset, ?string $moduleCode = null)` | PUT | `/dashboard-datasets/{id}` | UpdateDatasetDefinitionDto |
| Datasets | `deleteDataset(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard-datasets/{id}` | - |
| Datasets | `detectDatasetFields(string $id, ?string $moduleCode = null)` | GET | `/dashboard-datasets/{id}/detect-fields` | - |
| Datasets | `addDatasetField(string $id, array $field, ?string $moduleCode = null)` | POST | `/dashboard-datasets/{id}/fields` | AddDatasetFieldDto |
| Datasets | `updateDatasetField(string $fieldId, array $field, ?string $moduleCode = null)` | PUT | `/dashboard-datasets/fields/{fieldId}` | UpdateDatasetFieldDto |
| Datasets | `deleteDatasetField(string $fieldId, ?string $moduleCode = null)` | DELETE | `/dashboard-datasets/fields/{fieldId}` | - |
| Datasets | `saveDatasetParameters(string $id, array $parameters, ?string $moduleCode = null)` | PUT | `/dashboard-datasets/{id}/parameters` | DatasetParameterDto[] (JSON array) |
| Datasets | `getDatasetDropdownValues(string $id, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard-datasets/{id}/dropdown-values` | - |
| Datasets | `getDatasetDropdownOptions(string $id, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard-datasets/{id}/dropdown-options` | - |
| Datasets | `saveNewDataset(array $dataset, ?string $moduleCode = null)` | POST | `/dashboard-datasets/save` | SaveDatasetDefinitionDto |
| Datasets | `saveExistingDataset(array $dataset, ?string $moduleCode = null)` | PUT | `/dashboard-datasets/save` | SaveDatasetDefinitionDto |
| Datasets | `previewDatasetAs(string $id, array $request, ?string $moduleCode = null)` | POST | `/dashboard-datasets/{id}/preview-as` | PreviewDatasetAsRequest |
| Filters | `listFilters(?string $moduleScope = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard-filters` | - |
| Filters | `getFilter(string $id, ?string $moduleCode = null)` | GET | `/dashboard-filters/{id}` | - |
| Filters | `createFilter(array $filter, ?string $moduleCode = null)` | POST | `/dashboard-filters` | CreateDashboardFilterDefinitionDto |
| Filters | `updateFilter(string $id, array $filter, ?string $moduleCode = null)` | PUT | `/dashboard-filters/{id}` | UpdateDashboardFilterDefinitionDto |
| Filters | `deleteFilter(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard-filters/{id}` | - |
| Filters | `getFilterDropdownValues(string $id, ?string $moduleCode = null)` | GET | `/dashboard-filters/{id}/dropdown-values` | - |
| Filters | `getFilterDropdownOptions(string $id, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard-filters/{id}/dropdown-options` | - |
| Hierarchies | `listHierarchies(?string $module = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard/semantic/hierarchies` | - |
| Hierarchies | `listActiveHierarchies(array $query = [], ?string $moduleCode = null)` | GET | `/dashboard/semantic/hierarchies/active` | - |
| Hierarchies | `getHierarchy(string $id, ?string $moduleCode = null)` | GET | `/dashboard/semantic/hierarchies/{id}` | - |
| Hierarchies | `createHierarchy(array $hierarchy, ?string $moduleCode = null)` | POST | `/dashboard/semantic/hierarchies` | CreateHierarchyDto |
| Hierarchies | `updateHierarchy(string $id, array $hierarchy, ?string $moduleCode = null)` | PUT | `/dashboard/semantic/hierarchies/{id}` | UpdateHierarchyDto |
| Hierarchies | `deleteHierarchy(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/semantic/hierarchies/{id}` | - |
| Hierarchies | `getDatasetHierarchyLinkMap(string $datasetId, ?string $moduleCode = null)` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/linkmap` | - |
| Hierarchies | `validateDatasetHierarchyLink(string $datasetId, string $hierarchyId, ?string $moduleCode = null)` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | - |
| Hierarchies | `linkHierarchyToDataset(string $datasetId, array $link, ?string $moduleCode = null)` | POST | `/dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks` | DatasetHierarchyLinkRequest |
| Hierarchies | `saveHierarchyLinkAliases(string $id, array $aliases, ?string $moduleCode = null)` | PUT | `/dashboard/semantic/hierarchylinks/{id}/aliases` | map<string,string\|null> |
| Hierarchies | `unlinkHierarchy(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/semantic/hierarchylinks/{id}` | - |
| DrillPaths | `listDrillPaths(string $dashboardId, ?string $moduleCode = null)` | GET | `/dashboard/drillpaths` | - |
| DrillPaths | `createDrillPath(array $drillPath, ?string $moduleCode = null)` | POST | `/dashboard/drillpaths` | CreateDrillDownPathCommand |
| DrillPaths | `updateDrillPath(string $id, array $drillPath, ?string $moduleCode = null)` | PUT | `/dashboard/drillpaths/{id}` | UpdateDrillDownPathCommand |
| DrillPaths | `deleteDrillPath(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/drillpaths/{id}` | - |
| Metrics | `listMetrics(array $query = [], ?string $moduleCode = null)` | GET | `/dashboard/metrics` | - |
| Metrics | `getMetric(string $id, ?string $moduleCode = null)` | GET | `/dashboard/metrics/{id}` | - |
| Metrics | `createMetric(array $metric, ?string $moduleCode = null)` | POST | `/dashboard/metrics` | CreateMetricCommand (sent as `{"metric":…}`) |
| Metrics | `updateMetric(string $id, array $metric, ?string $moduleCode = null)` | PUT | `/dashboard/metrics/{id}` | UpdateMetricCommand (sent as `{"metric":…}`) |
| Metrics | `deleteMetric(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/metrics/{id}` | - |
| Dashboards | `getDashboard(string $id, bool $editMode = false, ?string $moduleCode = null)` | GET | `/dashboard/{id}` | - |
| Dashboards | `createDashboard(array $dashboard, ?string $moduleCode = null)` | POST | `/dashboard` | CreateDashboardDto |
| Dashboards | `updateDashboard(string $id, array $dashboard, ?string $moduleCode = null)` | PUT | `/dashboard/{id}` | UpdateDashboardDto |
| Dashboards | `deleteDashboard(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/{id}` | - |
| Dashboards | `cloneDashboard(array $request, ?string $moduleCode = null)` | POST | `/dashboard/child` | CreateChildDashboardDto |
| Dashboards | `saveDashboardLayout(string $id, array $layout, ?string $moduleCode = null)` | PUT | `/dashboard/{id}/layout` | SaveLayoutCommand |
| Dashboards | `saveDashboard(string $id, array $dashboard, ?string $moduleCode = null)` | PUT | `/dashboard/{id}/save` | SaveDashboardDto |
| Dashboards | `shareDashboard(string $id, array $shares, ?string $moduleCode = null)` | POST | `/dashboard/{id}/share` | ShareDashboardCommand |
| Dashboards | `unshareDashboard(string $id, array $principal, ?string $moduleCode = null)` | DELETE | `/dashboard/{id}/share` | UnshareDashboardCommand (DELETE with body) |
| Dashboards | `getDashboardPermissions(string $id, ?string $moduleCode = null)` | GET | `/dashboard/{id}/permissions` | - |
| Dashboards | `checkDashboardNameExists(string $name, array $query = [], ?string $moduleCode = null)` | GET | `/dashboard/validator/name/{name}` | - |
| Dashboards | `getRequiredDatasets(array $request, ?string $moduleCode = null)` | POST | `/dashboard/required-datasets` | GetRequiredDatasetsQuery |
| Dashboards | `publishDashboard(string $id, array\|string $publish, ?string $moduleCode = null)` | POST | `/dashboard/{id}/publish` | PublishDashboardCommand |
| Dashboards | `rollbackDashboard(string $id, array\|int $rollback, ?string $moduleCode = null)` | POST | `/dashboard/{id}/rollback` | RollbackDashboardCommand |
| Dashboards | `listDashboardVersions(string $id, ?string $moduleCode = null)` | GET | `/dashboard/{id}/versions` | - |
| Dashboards | `compareDashboardVersions(string $id, int $a, int $b, ?string $moduleCode = null)` | GET | `/dashboard/{id}/versions/compare` | - |
| Dashboards | `getAssignedFilters(string $id, ?string $moduleCode = null)` | GET | `/dashboard/{id}/assigned-filters` | - |
| Dashboards | `saveAssignedFilters(string $id, array $filters, ?string $moduleCode = null)` | PUT | `/dashboard/{id}/assigned-filters` | AssignedFilterDto[] (JSON array) |
| Widgets | `listChartTemplates(?string $moduleCode = null)` | GET | `/dashboard/charttemplates` | - |
| Widgets | `getWidgetDataBatch(array $items, ?string $moduleCode = null)` | POST | `/dashboard/widgets/data` | WidgetDataBatchItem[] (JSON array) |
| Widgets | `addWidget(array $widget, ?string $moduleCode = null)` | POST | `/dashboard/widgets` | AddWidgetCommand (sent as `{"widget":…}`) |
| Widgets | `updateWidget(string $id, array $widget, ?string $moduleCode = null)` | PUT | `/dashboard/widgets/{id}` | UpdateWidgetCommand (sent as `{"widget":…}`) |
| Widgets | `deleteWidget(string $id, ?string $moduleCode = null)` | DELETE | `/dashboard/widgets/{id}` | - |
| Widgets | `getWidgetData(string $id, ?array $request = null, ?string $moduleCode = null)` | POST | `/dashboard/widgets/{id}/data` | WidgetDataRequest (optional, may be empty/null) |
| Widgets | `drillDownWidget(string $id, array $request, ?string $moduleCode = null)` | POST | `/dashboard/widgets/{id}/drilldown` | DrillDownRequest |
| Widgets | `getWidgetDrillableFields(string $id, ?string $moduleCode = null)` | GET | `/dashboard/widgets/{id}/drillable-fields` | - |
| Widgets | `getWidgetHierarchyFieldMap(string $id, string $hierarchyId, ?string $moduleCode = null)` | GET | `/dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | - |
| Widgets | `crossDrillDownWidget(string $id, array $request, ?string $moduleCode = null)` | POST | `/dashboard/widgets/{id}/crossdrilldown` | CrossHierarchyDrillRequest |
| Export | `createExport(string $id, array $request = [], ?string $moduleCode = null)` | POST | `/dashboard/{id}/exports` | CreateDashboardExportDto |
| Export | `listMyExports(?string $moduleCode = null)` | GET | `/dashboard/exports` | - |
| Export | `getExport(string $jobId, ?string $moduleCode = null)` | GET | `/dashboard/exports/{jobId}` | - |
| Export | `downloadExport(string $jobId, ?string $moduleCode = null): DashboardFile` | GET | `/dashboard/exports/{jobId}/download` | - |
| Export | `dismissExport(string $jobId, ?string $moduleCode = null)` | DELETE | `/dashboard/exports/{jobId}` | - |
| Access | `getPrincipalAccess(Osos\DashboardHost\Enums\PrincipalType\|string $principalType, string $principalId, ?string $moduleCode = null)` | GET | `/dashboard-access/{principalType}/{principalId}` | - |
| Access | `savePrincipalAccess(Osos\DashboardHost\Enums\PrincipalType\|string $principalType, string $principalId, array $access, ?string $moduleCode = null)` | PUT | `/dashboard-access/{principalType}/{principalId}` | SavePrincipalAccessCommand |
| Access | `getDatasetAccess(string $id, ?string $moduleCode = null)` | GET | `/dashboard-datasets/{id}/access` | - |
| Access | `saveDatasetAccess(string $id, array $grants, ?string $moduleCode = null)` | PUT | `/dashboard-datasets/{id}/access` | DatasetAccessGrantDto[] (JSON array) |
| Hub/lists | `listPublishedDashboards(?string $moduleCode = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [])` | GET | `/dashboard` | - |
| Hub/lists | `getInsightHub(string $moduleCode, array $query = [])` | GET | `/dashboard/hub` | - |
| Hub/lists | `listAllDashboards(array $query = [], ?string $moduleCode = null)` | GET | `/dashboard/all` | - |
| Hub/lists | `listActiveDashboards(?string $moduleCode = null)` | GET | `/dashboard/active` | - |
| Hub/lists | `getDashboardsByIds(array $ids, ?string $moduleCode = null)` | GET | `/dashboard/ids` | - |

## 11. Development

```bash
composer install
composer test
```

The tests start a local mock Dashboard service with `php -S` on a free port; no real Dashboard service is needed. `CatalogCoverageTest` loads the endpoint catalog (`catalog/endpoints.json`, or the copy in `tests/Fixtures`) and checks that every endpoint has a public method that calls the right HTTP method, path, required query, module header and body shape.

The live end-to-end test (`tests/Live`) is skipped unless `OSOS_E2E_URL` is set. It also reads `OSOS_E2E_CLIENT_ID`, `OSOS_E2E_CLIENT_SECRET`, `OSOS_E2E_DB_HOST`, `OSOS_E2E_DB_PORT`, `OSOS_E2E_DB_NAME`, `OSOS_E2E_DB_USER`, `OSOS_E2E_DB_PASSWORD` and optionally `OSOS_E2E_REPORT` (a file for the step table). It uses a new tenant `php-e2e-<timestamp>` and a role `Sales-php-<timestamp>`, and deletes what it created.

```bash
vendor/bin/phpunit --testsuite Live
```

## Changes

- 1.2.0: `importSeedPackage` (seed default dashboards into tenants), `SeedPackage`, `SeedImportRequest`, `SeedImportResult`, `SeedImportException`.
- 1.1.0: one typed method per Dashboard.Web embed endpoint (107), integer enums, request builders, `DashboardFile` for downloads, `DashboardUser::$attributes`, client default module (`withModule`), list query values repeat the key, tokens cached per role/capability set.
- 0.1.0: token service, proxy, Laravel provider, plain PHP front controller.
