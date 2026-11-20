## Step 0 · Pick the way for each call

Every OSOS screen sends its calls to your back end. For each call you decide where it goes. Start with Way 1 for every page; move a single call to Way 2 or 3 only when you have a reason.

| | Way 1 · Proxy (Option B) | Way 2 · Your endpoint + OSOS (Option A) | Way 3 · Your endpoint + your data |
| --- | --- | --- | --- |
| The call goes to | `/osos-dashboard/api/v1/embed/**` (the library's route) | your endpoint, e.g. `/my-api/hub` | your endpoint, e.g. `/my-api/own/widgets/{id}/data` |
| Your back end does | nothing: the library forwards it | its own rule, then calls the OSOS method (`client.getInsightHub(...)`) | reads its own data and returns it in the OSOS JSON shape |
| You need to know | nothing about the JSON | the method name (API reference) | the JSON shape of that call (JSON formats) |
| Best for | everything, by default | audit, validation, renaming, filtering, extra values | numbers that must come from your own logic |

## Step 1 · Back end, once

Add the library, the settings and the user provider (Overview, Back end setup). After this, Way 1 works for every page with no more back-end code.

## Step 2 · Front end, once

### BundleJs (any page: JSP, Thymeleaf, PHP, React, Angular 5/13)

```html
<link rel="stylesheet" href="/osos-dashboard/styles.css">
<script src="/js/osos-bridge.js"></script>
<script type="module" src="/osos-dashboard/main.js"></script>
```

`/js/osos-bridge.js` sends every screen call to your back end. One route table decides the way per call:

```js
const PROXY = '/osos-dashboard/api/v1/embed';

// Way 2 and Way 3: calls you take over. Everything else uses Way 1.
const MY_ROUTES = [
  // [method, path pattern, your endpoint]
  // ['GET',  /^\/dashboard\/([0-9a-f-]{36})\?editMode=false$/, m => `/my-api/dashboards/${m[1]}`],
  // ['POST', /^\/dashboard\/widgets\/([0-9a-f-]{36})\/data$/,  m => `/my-api/own/widgets/${m[1]}/data`],
];

function target(method, path) {
  for (const [verb, pattern, to] of MY_ROUTES) {
    const m = verb === method && path.match(pattern);
    if (m) return to(m);
  }
  return PROXY + path;
}

document.addEventListener('osos-request', async e => {
  const { method, path, body, reply, fail } = e.detail;
  const r = await fetch(target(method, path), {
    method,
    headers: { 'Content-Type': 'application/json', 'X-Dashboard-Module': '<MODULE>' },
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!r.ok) return fail({ status: r.status, error: await r.json().catch(() => null) });
  if (path.split('?')[0].endsWith('/download')) return reply(r);
  const text = await r.text();
  reply(text ? JSON.parse(text) : null);
});
```

### npm (Angular 21)

```ts
providers: [
  provideHttpClient(withInterceptors([routeToMyApi, dashboardEmbedAuthInterceptor])),
  ...provideOsosDashboardEmbed({
    baseUrl: '/osos-dashboard',          // your back end; the screens call /osos-dashboard/api/v1/embed/**
    getToken: () => of(''),              // the proxy uses your login session, not a browser token
    getModule: () => '<MODULE>',
  }),
]
```

The screens call `{baseUrl}/api/v1/embed/...` with Angular `HttpClient`. To take a call over (Way 2 or 3), rewrite its URL in an interceptor; every other call goes to the proxy:

```ts
export const routeToMyApi: HttpInterceptorFn = (req, next) => {
  const path = req.url.split('/api/v1/embed')[1] ?? '';
  const m = req.method === 'GET' && path.match(/^\/dashboard\/([0-9a-f-]{36})$/);
  return next(m ? req.clone({ url: `/my-api/dashboards/${m[1]}` }) : req);
};
```

The npm form pages (dataset, filter, hierarchy, data connections, access) also hand their save and load to your own host component, so you can call your own endpoints there directly.

### Two rules for BundleJs pages

1. Set the builder's mode as a **property**, not an attribute: `builder.dashboardMode = 2` (edit). An attribute arrives as the text "2" and Save does nothing.
2. Wait until the elements are defined before you add them or listen to their events: `await customElements.whenDefined('osos-dashboard-builder')` (the same for every `osos-*` tag you use). `main.js` loads as a module, so the tags are defined a moment after the page starts.

```js
await customElements.whenDefined('osos-dashboard-builder');
const builder = document.createElement('osos-dashboard-builder');
builder.setAttribute('dashboard-id', id);
builder.dashboardMode = 2;                       // property, not attribute
builder.addEventListener('closed', showDashboardList);
slot.replaceChildren(builder);
```

## Step 3 · Way 2: your endpoint calls OSOS

```java
@RestController
@RequestMapping("/my-api")
public class MyDashboardController {
    private final OsosDashboardClient client;
    public MyDashboardController(OsosDashboardClient client) { this.client = client.withModule("<MODULE>"); }

    @GetMapping("/hub")
    public JsonNode hub() {
        JsonNode page = client.getInsightHub("<MODULE>", PageQuery.of(50, 0));
        // your rule: filter, rename, add values ...
        return page;
    }

    @GetMapping("/dashboards/{id}")
    public JsonNode dashboard(@PathVariable String id) {
        audit.log("opened", id);                               // your rule
        return client.getDashboard(id, false);
    }
}
```

```php
$client = $connection->client(currentUser(), '<MODULE>');
$hub = $client->getInsightHub('<MODULE>', ['$top' => 50, '$skip' => 0]);   // your rule around it
return json($hub->status, $hub->data);
```

## Step 4 · Way 3: your endpoint returns your data

Your endpoint returns exactly the JSON the screen expects for that call (JSON formats). Example: widget data for a bar chart from your own query.

```java
@PostMapping("/my-api/own/widgets/{id}/data")
public Map<String, Object> widgetData(@PathVariable String id) {
    List<SalesByBranch> rows = salesRepository.totalsByBranch();      // your query
    return Map.of(
        "rawRows", List.of(),
        "xyPayload", Map.of(
            "labels", rows.stream().map(SalesByBranch::branch).toList(),
            "values", rows.stream().map(SalesByBranch::amount).toList(),
            "kpi", rows.stream().mapToDouble(SalesByBranch::amount).sum()),
        "metadata", Map.of("dataShape", 0, "totalRows", rows.size(), "drillLevel", 0,
            "drillContext", List.of(), "drillMode", 0));
}
```

To show a whole dashboard from your own data, the viewer needs five answers: chart types, the dashboard, its filter bar, the export tray and one data answer per widget (JSON formats, Dashboard viewer). The POC (`OwnDataController.java`, `own-data.php`) does exactly this.

## Step 5 · Page by page

Each page is your page plus one OSOS screen. Way 1 needs only the code in the BundleJs or npm column.

| Page | What you build | BundleJs | npm |
| --- | --- | --- | --- |
| Insight Hub | a list of published dashboards (cards or table); a click opens the viewer | your list from `GET /dashboard/hub?moduleCode=<MODULE>`, then `<osos-dashboard-viewer dashboard-id="<id>">` | your list (same call), then route to `DashboardViewerPageComponent` |
| View a dashboard | nothing more | `<osos-dashboard-viewer dashboard-id="<id>">` | route `view/:id` to `DashboardViewerPageComponent` |
| Dashboards (designers) | a list from `GET /dashboard/all` with New, Edit, View, Delete | New: `<osos-create-dashboard>` (event `created`). Edit: `<osos-dashboard-builder dashboard-id="<id>">` with the property `builder.dashboardMode = 2` | New: `AddDashboardDialogComponent` in `MatDialog`. Edit: route `:id` to `DashboardBuilderPageComponent` |
| Publish | nothing: in the builder, Save ▾ then Save and publish | builder | builder |
| Datasets | a list from `GET /dashboard-datasets` with New, Edit, View, Delete | `<osos-dataset-form dataset-id="<id>" mode="update">` (mode `create`, `update` or `view`; events `saved`, `cancelled`) | your host component with `DatasetFormPageComponent` |
| Data connections | a page with an Add button | `<osos-data-sources>`; Add calls `element.openDialog()`; answer `connectorRequest` | your host component with `DataSourceManagementPageComponent` and `answerConnectorRequest(...)` |
| Filters | a list from `GET /dashboard-filters` | `<osos-filter-form filter-id="<id>" mode="update">` | `FilterFormPageComponent` |
| Hierarchies | a list from `GET /dashboard/semantic/hierarchies` | `<osos-hierarchy-form hierarchy-id="<id>" mode="update">` | `HierarchyFormPageComponent` |
| Access | your roles and users (from your database) | `<osos-access>` with `principals`; answer its events | `AccessPageComponent` |

Check a page in Way 1 first. Then move single calls to Way 2 or 3 with the route table (BundleJs) or the interceptor (npm) and test that page again.
