# OSOS Dashboard in your Java product: Option B guide

For: the Java (Spring Boot) product team.
You get the full OSOS Dashboard in your product: Insight Hub, dashboard create, edit, view, widgets, publish, datasets, data connections, filters, hierarchies, access by role and user, and export.

With Option B you write **one Java class** and **one small JavaScript bridge**. You do not write an endpoint for each Dashboard call.

---

## 1. How it works

```
Browser (your page + OSOS Dashboard elements)
   │  every Dashboard call is an "osos-request" event
   ▼
Your JS bridge  ── fetch ──►  YOUR back end:  /osos-dashboard/api/v1/embed/**
                                 │  osos-dashboard-host library (the proxy)
                                 │  adds the Dashboard token for the signed-in user
                                 ▼
                              OSOS Dashboard service (Dashboard.Web)
```

- The browser **never** calls the Dashboard service. It calls only your back end.
- The client secret and the Dashboard token stay in your back end.
- Each call runs as the signed-in user: your roles, your user id and your tenant.

**What OSOS gives you**

| Item | Where |
| --- | --- |
| Java library `om.osos:osos-dashboard-host:1.1.0` | Nexus `maven-releases` |
| Browser package `@osos/dashboard-js` (Web Components: `main.js`, `styles.css`, `media/`, `assets/`) | Nexus npm (`npm-hosted`). Until it is published, OSOS sends you the `.tgz`. |
| Dashboard service URL, client id and client secret | Sent to you privately. Never put the secret in Git, in a ticket or in the browser. |

**What you build**

| You build | Size |
| --- | --- |
| `OsosDashboardUserProvider`: who is signed in (id, roles, capabilities, tenant) | One class |
| The JS bridge that forwards `osos-request` to your back end | About 30 lines, once |
| Your menu pages: lists with New / Edit / View / Delete buttons that open the OSOS elements | One page per menu item (section 6) |
| An endpoint that returns **your** roles and users, for the Access page | One endpoint |

---

## 2. Back end setup

### 2.1 Dependency

```xml
<repositories>
    <repository>
        <id>nexus-releases</id>
        <url>https://nexus-repo-dev.gears-int.com/repository/maven-releases/</url>
    </repository>
</repositories>

<dependency>
    <groupId>om.osos</groupId>
    <artifactId>osos-dashboard-host</artifactId>
    <version>1.1.0</version>
</dependency>
```

Requirements: Java 17+, Spring Boot 3.x (Spring MVC). If Nexus needs a login, add a `<server>` with id `nexus-releases` to `~/.m2/settings.xml`.

### 2.2 `application.yml`

```yaml
osos:
  dashboard:
    base-url: ${OSOS_DASHBOARD_URL}
    client-id: ${OSOS_DASHBOARD_CLIENT_ID}
    client-secret: ${OSOS_DASHBOARD_CLIENT_SECRET}
    route-prefix: /osos-dashboard/api/v1/embed
    proxy-enabled: true
    request-timeout-seconds: 120
```

`proxy-enabled: true` is Option B. The library registers the route `/osos-dashboard/api/v1/embed/**` (all methods) in your app.

### 2.3 The only Java class: the signed-in user

```java
@Component
public class MyDashboardUserProvider implements OsosDashboardUserProvider {

    @Override
    public DashboardUser currentUser(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof AppUser user)) {
            return null;                                   // the proxy answers 401
        }
        return new DashboardUser(
                String.valueOf(user.getId()),              // your user id
                user.getEmail(),
                user.getFullName(),
                user.getRoleNames(),                       // your role names, e.g. ["Sales", "Manager"]
                capabilitiesOf(user),                      // see 2.4
                user.getTenantCode());                     // your tenant / company id, or null
    }

    private List<String> capabilitiesOf(AppUser user) {
        if (user.hasRole("Admin")) return List.of("TenantAdmin");
        if (user.hasRole("DashboardDesigner")) return List.of("Viewer", "Builder", "DatasetAdmin");
        return List.of("Viewer");
    }
}
```

| Field | Rule |
| --- | --- |
| `id` | Your own user id. Grants to a single user use this id. |
| `roles` | Your own role names. Grants to a role match these strings **exactly** (case-sensitive). |
| `capabilities` | What the user may do in the Dashboard (2.4). |
| `tenantId` | Your tenant or company id: letters, digits, `.`, `_`, `-`. Users of different tenants never see each other's dashboards, datasets, filters or grants. Use `null` if your product has one tenant. |

### 2.4 Capabilities per kind of user

Capabilities are **not hierarchical**. Always include `Viewer` for anyone who must open screens, because every read needs it. `TenantAdmin` passes every check.

| User | Capabilities | Can do |
| --- | --- | --- |
| Viewer | `Viewer` | Insight Hub, open published dashboards, drill down, export |
| Dashboard designer | `Viewer`, `Builder` | + create, edit, clone, delete, publish dashboards, widgets, filters |
| Data designer | `Viewer`, `Builder`, `DatasetAdmin` | + datasets, hierarchies, metrics, Access page, see data connections |
| Connection admin | `Viewer`, `DatasetAdmin`, `ConnectionAdmin` | + create, change and delete data connections |
| Admin | `TenantAdmin` | everything, and grants on every dashboard of the tenant |

The capability is the first gate. Each dashboard and dataset also has its own grants (section 7).

### 2.5 Protect the route

```java
http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/osos-dashboard/api/**").authenticated()
        .anyRequest().authenticated());
```

If you use CSRF tokens, either send your CSRF header from the bridge (3.2) or exclude `/osos-dashboard/api/**`.

### 2.6 Check it

```bash
curl -b "JSESSIONID=..." https://your-app/osos-dashboard/api/v1/embed/me/capabilities
curl -b "JSESSIONID=..." https://your-app/osos-dashboard/api/v1/embed/config
```

`me/capabilities` shows the Dashboard user id, the roles and the capabilities that the Dashboard sees for the signed-in user.

The back end is now done. Every Dashboard call (all 107 endpoints in section 9) already works through this one route.

---

## 3. Front end setup

### 3.1 Serve the package

Copy the content of `@osos/dashboard-js` (`main.js`, all `chunk-*.js`, `styles.css`, `media/`, `assets/`) to your static folder, for example `src/main/resources/static/osos-dashboard/`. Load it once on the pages that show Dashboard screens:

```html
<link rel="stylesheet" href="/osos-dashboard/styles.css">
<script type="module" src="/osos-dashboard/main.js"></script>
```

`main.js` fires `osos-dashboard-ready` on `document` when the tags are defined. Nothing is loaded from the internet.

### 3.2 The bridge (write once, include on every Dashboard page)

```html
<script>
  const OSOS_API = '/osos-dashboard/api/v1/embed';
  window.ososModule = null;                         // set per page, e.g. 'SALES' (3.3)

  document.addEventListener('osos-request', async e => {
    const { method, path, body, reply, fail } = e.detail;
    const headers = { 'Content-Type': 'application/json', Accept: 'application/json' };
    if (window.ososModule) headers['X-Dashboard-Module'] = window.ososModule;
    try {
      const response = await fetch(OSOS_API + path, {
        method,
        headers,
        credentials: 'same-origin',
        body: body === undefined ? undefined : JSON.stringify(body),
      });
      if (!response.ok) {
        const text = await response.text();
        fail({ status: response.status, error: text ? safeJson(text) : null });
        return;
      }
      if (path.split('?')[0].endsWith('/download')) {
        reply(response);                            // export file: hand over the raw response
        return;
      }
      const text = await response.text();
      reply(text ? JSON.parse(text) : null);        // 204 and empty bodies give null
    } catch (error) {
      fail({ status: 0, error });
    }
  });

  function safeJson(text) {
    try { return JSON.parse(text); } catch { return { message: text }; }
  }

  function ososApi(method, path, body) {
    return fetch(OSOS_API + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(window.ososModule ? { 'X-Dashboard-Module': window.ososModule } : {}) },
      credentials: 'same-origin',
      body: body === undefined ? undefined : JSON.stringify(body),
    }).then(async r => {
      const text = await r.text();
      if (!r.ok) throw { status: r.status, error: text ? safeJson(text) : null };
      return text ? JSON.parse(text) : null;
    });
  }
</script>
```

- Elements fire `osos-request` for every call. The bridge sends it to your back end and gives the answer back with `reply` or the error with `fail`.
- `ososApi(...)` is for your own list pages (section 6). It goes through the same route.
- Keep the rules: `reply(response)` only for `/download`, and `null` for empty bodies (for example `204` on dismiss export).

### 3.3 Modules (optional)

If your product has modules (Sales, HR...), set `window.ososModule = 'SALES'` on that module's pages. Dashboards, metrics and hierarchies are then created in and read from that module plus `GLOBAL`. Without it, calls use the tenant's default module. The module list is seeded once with `PUT /modules` by a `TenantAdmin` (section 8, step 0).

### 3.4 Look and feel

The Dashboard styles stay inside the elements (`.osos-dashboard`), so they do not change your page. Use your brand colours with CSS variables:

```css
:root {
  --osos-primary: #0b5fff;
  --osos-primary-dark: #0846c2;
  --osos-font-family: 'Inter', Arial, sans-serif;
  --osos-font-size: 13px;
}
```

Dark mode: `data-mode="dark"` on `html`. Arabic / RTL: `dir="rtl"`.

---

## 4. The elements

| Tag | Use it for | Inputs | Events (`event.detail`) |
| --- | --- | --- | --- |
| `osos-create-dashboard` | New dashboard dialog (name, module, clone from) | none (opens when attached; `open()` opens it again) | `created` (new id), `cancelled` |
| `osos-dashboard-builder` | Edit a dashboard: widgets, layout, filter bar, publish, versions | `dashboard-id`, `dashboard-mode` (`1` view, `2` edit) | `closed`, `previewRequested` (id), `cloned` (new id) |
| `osos-dashboard-viewer` | Open a published dashboard: data, drill down, filters, export | `dashboard-id`, `embedded` | none |
| `osos-dataset-form` | Create, edit, view a dataset | `dataset-id`, `mode` (`create`, `update`, `view`) | `saved` (id), `cancelled`, `failed` |
| `osos-filter-form` | Create, edit, view a filter | `filter-id`, `mode` | `saved` (id), `cancelled`, `failed` |
| `osos-hierarchy-form` | Create, edit, view a hierarchy | `hierarchy-id`, `mode` | `saved` (id), `cancelled`, `failed` |
| `osos-data-sources` | Data connections page | properties `dataSources`, `features`, `isLoading`, `testingId` | `connectorRequest`, `saved`, `testConnection`, `deleteDataSource` |
| `osos-access` | Access page: grant dashboards and datasets to your roles and users | properties `principals`, `access`, `loading` | `principalSelected`, `save`, `dashboardOptionsRequest`, `datasetOptionsRequest`, `datasetFieldsRequest` |

Every element loads its own data by id through the bridge. The packages have **no list pages**: lists are your pages (section 6).

---

## 5. Your menu

| Menu item | Who sees it | Your page |
| --- | --- | --- |
| Insight Hub | everyone (`Viewer`) | 6.1 |
| Dashboards | designers (`Builder`) | 6.2 |
| Datasets | data designers (`DatasetAdmin`) | 6.3 |
| Data connections | `DatasetAdmin` to view, `ConnectionAdmin` to change | 6.4 |
| Filters | `Builder` | 6.5 |
| Hierarchies | `DatasetAdmin` | 6.5 |
| Dashboard access | `DatasetAdmin` / `TenantAdmin` | 6.6 |

Show a menu item from the user's capabilities (`GET /me/capabilities` or your own roles).

---

## 6. Pages and CRUD flows

All list calls take OData paging: `$top`, `$skip`, `$count=true`, optional `$filter` (for example `contains(tolower(name),'sales')`) and `$orderby`. The response is `{ count, items }`.

Every page below has a `<div id="slot"></div>` where the element is placed.

### 6.1 Insight Hub (view published dashboards)

```js
window.ososModule = 'SALES';
const page = await ososApi('GET', `/dashboard/hub?moduleCode=SALES&$top=20&$skip=0&$count=true`);
renderCards(page.items, dashboard => openViewer(dashboard.id));   // your own cards / table

function openViewer(id) {
  const viewer = document.createElement('osos-dashboard-viewer');
  viewer.setAttribute('dashboard-id', id);
  document.getElementById('slot').replaceChildren(viewer);
}
```

The hub shows only **published** dashboards that the user may view: dashboards of `GLOBAL` plus the given module. Widget data, drill down, filter values and **export** all happen inside the viewer: you write nothing for them. The viewer's export tray lists, downloads and dismisses the user's export files.

### 6.2 Dashboards (create, edit, view, clone, delete, publish)

```js
async function loadDashboards(skip = 0, search = '') {
  const filter = search ? `&$filter=contains(tolower(name),'${search.toLowerCase()}')` : '';
  const page = await ososApi('GET', `/dashboard/all?$top=20&$skip=${skip}&$count=true${filter}`);
  renderTable(page.items, page.count);           // columns: name, module, status, owner, updated
}

function newDashboard() {
  const dialog = document.createElement('osos-create-dashboard');
  dialog.addEventListener('created', e => editDashboard(e.detail));
  dialog.addEventListener('cancelled', () => dialog.remove());
  document.body.appendChild(dialog);
}

function editDashboard(id) {
  const builder = document.createElement('osos-dashboard-builder');
  builder.setAttribute('dashboard-id', id);
  builder.setAttribute('dashboard-mode', '2');
  builder.addEventListener('closed', () => showDashboardList());
  builder.addEventListener('previewRequested', e => openViewer(e.detail));
  builder.addEventListener('cloned', e => editDashboard(e.detail));
  document.getElementById('slot').replaceChildren(builder);
}

async function deleteDashboard(id) {
  if (!confirmDelete()) return;                  // your own confirm dialog
  await ososApi('DELETE', `/dashboard/${id}`);
  loadDashboards();
}
```

| Action | Where it happens |
| --- | --- |
| List, search, page | your page: `GET /dashboard/all` |
| New | `osos-create-dashboard` (name check, create, or clone from another) |
| Edit: header, widgets (add, change, remove), layout, filter bar | `osos-dashboard-builder` |
| Publish | `osos-dashboard-builder` (Publish button) |
| Version list, compare, rollback (optional) | no OSOS screen yet: `GET /dashboard/{id}/versions`, `GET /dashboard/{id}/versions/compare`, `POST /dashboard/{id}/rollback` from your own page |
| View | `osos-dashboard-viewer` (or builder with `dashboard-mode="1"`) |
| Delete | your page: `DELETE /dashboard/{id}` |
| Share with roles and users | Access page (6.6) |

A new dashboard is a **draft** until it is published. Only published dashboards appear in the Insight Hub.

### 6.3 Datasets (create, edit, view, delete)

```js
async function loadDatasets(skip = 0) {
  const page = await ososApi('GET', `/dashboard-datasets?$top=20&$skip=${skip}&$count=true`);
  renderTable(page.items, page.count);           // columns: code, name, data connection, status
}

function openDataset(id, mode) {                 // mode: 'create' | 'update' | 'view'
  const form = document.createElement('osos-dataset-form');
  if (id) form.setAttribute('dataset-id', id);
  form.setAttribute('mode', mode);
  form.addEventListener('saved', () => showDatasetList());
  form.addEventListener('cancelled', () => showDatasetList());
  form.addEventListener('failed', e => showError(e.detail));
  document.getElementById('slot').replaceChildren(form);
}

async function deleteDataset(id) {
  await ososApi('DELETE', `/dashboard-datasets/${id}`);
  loadDatasets();
}
```

Inside the form the user picks a data connection, writes SQL or uses the query designer, detects fields, sets field types and query parameters, and saves. The creator owns the dataset. Other users need a dataset grant (6.6).

To change a dataset: open it with `mode = 'update'`, change it and save. Widgets that use it read the new fields.

### 6.4 Data connections (create, edit, test, permissions, delete)

This element asks the host for each call with `connectorRequest`. Answer it with the route table below.

```js
const sources = document.createElement('osos-data-sources');
sources.features = { isEnabled: true, isMySqlEnabled: true };
document.getElementById('slot').replaceChildren(sources);

async function loadSources() {
  sources.isLoading = true;
  sources.dataSources = await ososApi('GET', '/data-sources');
  sources.isLoading = false;
}
loadSources();

const enc = encodeURIComponent;
const connectorCalls = {
  getTypes:         ()           => ososApi('GET', '/data-sources/types'),
  getAll:           ()           => ososApi('GET', '/data-sources'),
  getById:          id           => ososApi('GET', `/data-sources/${id}`),
  create:           request      => ososApi('POST', '/data-sources', request),
  update:           (id, req)    => ososApi('PUT', `/data-sources/${id}`, req),
  delete:           id           => ososApi('DELETE', `/data-sources/${id}`),
  test:             request      => ososApi('POST', '/data-sources/test', request),
  testSaved:        id           => ososApi('POST', `/data-sources/${id}/test`),
  getObjects:       id           => ososApi('GET', `/data-sources/${id}/objects`),
  getColumns:       (id, o)      => ososApi('GET', `/data-sources/${id}/columns?schema=${enc(o.schema)}&name=${enc(o.name)}`),
  getRelationships: id           => ososApi('GET', `/data-sources/${id}/relationships`),
  previewObject:    (id, o)      => ososApi('POST', `/data-sources/${id}/preview`, o),
  getPermissions:   id           => ososApi('GET', `/data-sources/${id}/permissions`),
  savePermissions:  (id, list)   => ososApi('PUT', `/data-sources/${id}/permissions`, list),
  renderDesign:     (id, design) => ososApi('POST', `/data-source-queries/${id}/design/render`, { design }),
  validateFormula:  (id, req)    => ososApi('POST', `/data-source-queries/${id}/design/validate-formula`, req),
  previewQuery:     (id, req)    => ososApi('POST', `/data-source-queries/${id}/preview`, req),
  describeQuery:    (id, req)    => ososApi('POST', `/data-source-queries/${id}/describe`, req),
  listPrincipals:   ()           => fetch('/api/my-roles-and-users').then(r => r.json()),
};

sources.addEventListener('connectorRequest', e => {
  const { method, args } = e.detail.args;
  e.detail.reply(connectorCalls[method](...args));
});
sources.addEventListener('saved', () => loadSources());
sources.addEventListener('testConnection', async e => {
  sources.testingId = e.detail;
  try { showResult(await connectorCalls.testSaved(e.detail)); } finally { sources.testingId = null; }
});
sources.addEventListener('deleteDataSource', async e => {
  await connectorCalls.delete(e.detail.id);
  loadSources();
});
```

- `reply(...)` accepts a promise.
- `listPrincipals` is **your** endpoint. Return `{ "users": [{ "id": "...", "name": "..." }], "roles": [{ "id": "Sales", "name": "Sales" }] }`. Ids must be the same values you send in `DashboardUser` (`id` and `roles`).
- The database password is sent once on create or update and is never returned.

### 6.5 Filters and hierarchies

Same pattern as datasets:

| Page | List | Form | Delete |
| --- | --- | --- | --- |
| Filters | `GET /dashboard-filters` | `osos-filter-form` (`filter-id`, `mode`) | `DELETE /dashboard-filters/{id}` |
| Hierarchies | `GET /dashboard/semantic/hierarchies` | `osos-hierarchy-form` (`hierarchy-id`, `mode`) | `DELETE /dashboard/semantic/hierarchies/{id}` |

A filter appears in a dashboard's filter bar after the designer adds it in the builder.

### 6.6 Dashboard access (role based and user based)

You give the page **your** roles and users. The element loads and saves the grants.

```js
const access = document.createElement('osos-access');
document.getElementById('slot').replaceChildren(access);

const mine = await fetch('/api/my-roles-and-users').then(r => r.json());
access.principals = [
  ...mine.roles.map(r => ({ id: r.id, name: r.name, type: 'Role', meta: `${r.userCount ?? ''} users` })),
  ...mine.users.map(u => ({ id: u.id, name: u.name, type: 'User', meta: u.email })),
];

async function loadAccess(principal) {
  access.loading = true;
  access.access = await ososApi('GET', `/dashboard-access/${principal.type}/${encodeURIComponent(principal.id)}`);
  access.loading = false;
}

access.addEventListener('principalSelected', e => loadAccess(e.detail));
access.addEventListener('save', async e => {
  const { principal, request } = e.detail;
  await ososApi('PUT', `/dashboard-access/${principal.type}/${encodeURIComponent(principal.id)}`, request);
  loadAccess(principal);
});

access.addEventListener('dashboardOptionsRequest', e => {
  const { skip, take } = e.detail.args;
  e.detail.reply(Promise.all([
    ososApi('GET', `/dashboard/all?$top=${take}&$skip=${skip}&$count=true`),
    ososApi('GET', '/me/capabilities'),
  ]).then(([page, me]) => {
    const admin = (me.capabilities ?? []).some(c => c.toLowerCase() === 'tenantadmin');
    const items = (page.items ?? []).filter(d => admin || d.ownerId?.toLowerCase() === me.userId?.toLowerCase());
    const received = page.items?.length ?? 0;
    return { items: items.map(d => ({ id: d.id, name: d.name })), hasMore: received > 0 && skip + received < page.count };
  }));
});

access.addEventListener('datasetOptionsRequest', e => {
  const { skip, take } = e.detail.args;
  e.detail.reply(ososApi('GET', `/dashboard-datasets?$top=${take}&$skip=${skip}&$count=true`)
    .then(page => {
      const received = page.items?.length ?? 0;
      return { items: page.items.map(d => ({ id: d.id, name: d.name })), hasMore: received > 0 && skip + received < page.count };
    }));
});

access.addEventListener('datasetFieldsRequest', e => {
  e.detail.reply(ososApi('GET', `/dashboard-datasets/${e.detail.args}`).then(d => d.fields ?? []));
});
```

On this page an admin picks a role (for example `Sales`) or one user, then:
- adds dashboards with the bits View, Edit, Delete, Share, Export, Clone;
- adds datasets with level Use, Manage or Owner, an optional row rule (for example "Branch = the user's branch") and hidden columns.

---

## 7. Who sees what

- A user sees a published dashboard when they own it, or when there is a grant for their user id or for one of their roles. To open it they need the **View** bit.
- Each widget also needs **Use** on its dataset for that user or role. Without it, that widget's data is refused. Grant the dashboard and its datasets together.
- Export needs the **Export** bit on the dashboard.
- Only the dashboard owner, or a `TenantAdmin`, can grant a dashboard. A dataset grant needs **Manage** on the dataset.
- Role grants match your role names exactly. When you change a user's roles in your product, the next token carries the new roles. Nothing needs to be synced.
- Tenants are fully separate. The same role name (for example `Sales`) in two tenants gives two separate sets of grants.

---

## 8. First setup, end to end (do it once per tenant)

| Step | Who | Where | Endpoint |
| --- | --- | --- | --- |
| 0. Seed your modules (optional) | `TenantAdmin` | a setup script, or your admin page | `PUT /modules` |
| 1. Create the data connection, test it | `ConnectionAdmin` | 6.4 | `POST /data-sources`, `POST /data-sources/{id}/test` |
| 2. Allow designers to use the connection | `ConnectionAdmin` | 6.4 (permissions) | `PUT /data-sources/{id}/permissions` |
| 3. Create the dataset | `DatasetAdmin` | 6.3 | `POST /dashboard-datasets/save` |
| 4. Create filters (optional) | `Builder` | 6.5 | `POST /dashboard-filters` |
| 5. Create the dashboard | `Builder` | 6.2 New | `POST /dashboard` |
| 6. Add widgets, layout and the filter bar | `Builder` | 6.2 builder | `POST /dashboard/widgets`, `PUT /dashboard/{id}/layout`, `PUT /dashboard/{id}/assigned-filters` |
| 7. Publish | `Builder` | builder | `POST /dashboard/{id}/publish` |
| 8. Grant the dashboard and its dataset to a role or user | `DatasetAdmin` / owner / `TenantAdmin` | 6.6 | `PUT /dashboard-access/{Role\|User}/{id}` |
| 9. The user opens the Insight Hub and the dashboard | `Viewer` | 6.1 | `GET /dashboard/hub`, `GET /dashboard/{id}`, `POST /dashboard/widgets/{id}/data` |
| 10. The user exports | `Viewer` with the Export bit | viewer | `POST /dashboard/{id}/exports`, then download |

---

## 9. All 107 endpoints

Every path is under your route `/osos-dashboard/api/v1/embed`. With Option B they all work through the proxy: **you do not write any of them**.

- **Used by**: the screen that makes the call. "Your page" means your own list page or setup code makes the call. "—" means no OSOS screen needs it: call it only if you build your own feature.
- **Capability**: the capability the token needs. `TenantAdmin` passes all.
- **Module**: ✓ means the call reads the `X-Dashboard-Module` header.
- **Java method**: the same call in `OsosDashboardClient`, if you ever need it from Java code (Option A, scheduled jobs).

The 33 calls marked "—" (dataset field CRUD, drill paths, metrics, share and unshare, versions and rollback, per-dataset access, preview as a user, batch widget data, and a few lists) already work through the proxy. You need them only for an extra feature of your own, for example a version history page or a script that creates datasets.

### Config/Session

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `requestToken` | POST | `/token` | none (anonymous, client id/secret) |  | Library (server side) |
| `getConfig` | GET | `/config` | Viewer |  | Elements (start-up) |
| `getMyCapabilities` | GET | `/me/capabilities` | Viewer |  | Your menu, Access page (6.6) |

### Modules

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listModules` | GET | `/modules` | Viewer |  | Your page (module picker) |
| `seedModules` | PUT | `/modules` | TenantAdmin |  | Setup (step 0) |

### DataSources

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listDataSourceTypes` | GET | `/data-sources/types` | DatasetAdmin | ✓ | osos-data-sources |
| `listDataSources` | GET | `/data-sources` | DatasetAdmin | ✓ | Data connections (6.4) |
| `getDataSource` | GET | `/data-sources/{id}` | DatasetAdmin | ✓ | osos-data-sources |
| `createDataSource` | POST | `/data-sources` | ConnectionAdmin | ✓ | osos-data-sources |
| `updateDataSource` | PUT | `/data-sources/{id}` | ConnectionAdmin | ✓ | osos-data-sources |
| `deleteDataSource` | DELETE | `/data-sources/{id}` | ConnectionAdmin | ✓ | Data connections (6.4) |
| `testDataSourceSettings` | POST | `/data-sources/test` | ConnectionAdmin | ✓ | osos-data-sources |
| `testDataSource` | POST | `/data-sources/{id}/test` | ConnectionAdmin | ✓ | Data connections (6.4) |
| `listDataSourceObjects` | GET | `/data-sources/{id}/objects` | DatasetAdmin | ✓ | osos-data-sources, osos-dataset-form |
| `listDataSourceColumns` | GET | `/data-sources/{id}/columns` | DatasetAdmin | ✓ | osos-data-sources, osos-dataset-form |
| `listDataSourceRelationships` | GET | `/data-sources/{id}/relationships` | DatasetAdmin | ✓ | osos-data-sources, osos-dataset-form |
| `previewDataSourceObject` | POST | `/data-sources/{id}/preview` | DatasetAdmin | ✓ | osos-data-sources, osos-dataset-form |
| `getDataSourcePermissions` | GET | `/data-sources/{id}/permissions` | DatasetAdmin | ✓ | osos-data-sources |
| `saveDataSourcePermissions` | PUT | `/data-sources/{id}/permissions` | ConnectionAdmin | ✓ | osos-data-sources |
| `renderQueryDesign` | POST | `/data-source-queries/{id}/design/render` | DatasetAdmin | ✓ | osos-dataset-form (query designer) |
| `validateQueryFormula` | POST | `/data-source-queries/{id}/design/validate-formula` | DatasetAdmin | ✓ | osos-dataset-form (query designer) |
| `previewDataSourceQuery` | POST | `/data-source-queries/{id}/preview` | DatasetAdmin | ✓ | osos-dataset-form (query designer) |
| `describeDataSourceQuery` | POST | `/data-source-queries/{id}/describe` | DatasetAdmin | ✓ | osos-dataset-form (query designer) |

### Datasets

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listDatasets` | GET | `/dashboard-datasets` | Viewer | ✓ | Your page (6.3), builder, Access page |
| `getDataset` | GET | `/dashboard-datasets/{id}` | Viewer | ✓ | osos-dataset-form, builder, Access page |
| `createDataset` | POST | `/dashboard-datasets` | DatasetAdmin | ✓ | — |
| `updateDataset` | PUT | `/dashboard-datasets/{id}` | DatasetAdmin | ✓ | — |
| `deleteDataset` | DELETE | `/dashboard-datasets/{id}` | DatasetAdmin | ✓ | Your page (6.3) |
| `detectDatasetFields` | GET | `/dashboard-datasets/{id}/detect-fields` | Viewer | ✓ | osos-dataset-form |
| `addDatasetField` | POST | `/dashboard-datasets/{id}/fields` | DatasetAdmin | ✓ | — |
| `updateDatasetField` | PUT | `/dashboard-datasets/fields/{fieldId}` | DatasetAdmin | ✓ | — |
| `deleteDatasetField` | DELETE | `/dashboard-datasets/fields/{fieldId}` | DatasetAdmin | ✓ | — |
| `saveDatasetParameters` | PUT | `/dashboard-datasets/{id}/parameters` | DatasetAdmin | ✓ | — |
| `getDatasetDropdownValues` | GET | `/dashboard-datasets/{id}/dropdown-values` | Viewer | ✓ | builder, viewer |
| `getDatasetDropdownOptions` | GET | `/dashboard-datasets/{id}/dropdown-options` | Viewer | ✓ | osos-dataset-form, osos-filter-form |
| `saveNewDataset` | POST | `/dashboard-datasets/save` | DatasetAdmin | ✓ | osos-dataset-form |
| `saveExistingDataset` | PUT | `/dashboard-datasets/save` | DatasetAdmin | ✓ | osos-dataset-form |
| `previewDatasetAs` | POST | `/dashboard-datasets/{id}/preview-as` | DatasetAdmin | ✓ | — |

### Filters

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listFilters` | GET | `/dashboard-filters` | Viewer | ✓ | Your page (6.5), builder |
| `getFilter` | GET | `/dashboard-filters/{id}` | Viewer | ✓ | osos-filter-form |
| `createFilter` | POST | `/dashboard-filters` | Builder | ✓ | osos-filter-form |
| `updateFilter` | PUT | `/dashboard-filters/{id}` | Builder | ✓ | osos-filter-form |
| `deleteFilter` | DELETE | `/dashboard-filters/{id}` | Builder | ✓ | Your page (6.5) |
| `getFilterDropdownValues` | GET | `/dashboard-filters/{id}/dropdown-values` | Viewer | ✓ | viewer (filter bar) |
| `getFilterDropdownOptions` | GET | `/dashboard-filters/{id}/dropdown-options` | Viewer | ✓ | viewer (filter bar) |

### Hierarchies

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listHierarchies` | GET | `/dashboard/semantic/hierarchies` | Viewer | ✓ | Your page (6.5) |
| `listActiveHierarchies` | GET | `/dashboard/semantic/hierarchies/active` | Viewer | ✓ | builder, viewer (hierarchy drill) |
| `getHierarchy` | GET | `/dashboard/semantic/hierarchies/{id}` | Viewer | ✓ | osos-hierarchy-form |
| `createHierarchy` | POST | `/dashboard/semantic/hierarchies` | DatasetAdmin | ✓ | osos-hierarchy-form |
| `updateHierarchy` | PUT | `/dashboard/semantic/hierarchies/{id}` | DatasetAdmin | ✓ | osos-hierarchy-form |
| `deleteHierarchy` | DELETE | `/dashboard/semantic/hierarchies/{id}` | DatasetAdmin | ✓ | Your page (6.5) |
| `getDatasetHierarchyLinkMap` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/linkmap` | Viewer | ✓ | — |
| `validateDatasetHierarchyLink` | GET | `/dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | Viewer | ✓ | osos-hierarchy-form |
| `linkHierarchyToDataset` | POST | `/dashboard/semantic/dashboard-datasets/{datasetId}/hierarchylinks` | DatasetAdmin | ✓ | — |
| `saveHierarchyLinkAliases` | PUT | `/dashboard/semantic/hierarchylinks/{id}/aliases` | DatasetAdmin | ✓ | — |
| `unlinkHierarchy` | DELETE | `/dashboard/semantic/hierarchylinks/{id}` | DatasetAdmin | ✓ | — |

### DrillPaths

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listDrillPaths` | GET | `/dashboard/drillpaths` | Viewer | ✓ | — |
| `createDrillPath` | POST | `/dashboard/drillpaths` | Builder | ✓ | — |
| `updateDrillPath` | PUT | `/dashboard/drillpaths/{id}` | Builder | ✓ | — |
| `deleteDrillPath` | DELETE | `/dashboard/drillpaths/{id}` | Builder | ✓ | — |

### Metrics

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listMetrics` | GET | `/dashboard/metrics` | Viewer | ✓ | — |
| `getMetric` | GET | `/dashboard/metrics/{id}` | Viewer | ✓ | — |
| `createMetric` | POST | `/dashboard/metrics` | DatasetAdmin | ✓ | — |
| `updateMetric` | PUT | `/dashboard/metrics/{id}` | DatasetAdmin | ✓ | — |
| `deleteMetric` | DELETE | `/dashboard/metrics/{id}` | DatasetAdmin | ✓ | — |

### Dashboards

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `getDashboard` | GET | `/dashboard/{id}` | Viewer | ✓ | builder, viewer |
| `createDashboard` | POST | `/dashboard` | Builder | ✓ | osos-create-dashboard |
| `updateDashboard` | PUT | `/dashboard/{id}` | Builder | ✓ | builder |
| `deleteDashboard` | DELETE | `/dashboard/{id}` | Builder | ✓ | Your page (6.2) |
| `cloneDashboard` | POST | `/dashboard/child` | Builder | ✓ | osos-create-dashboard, builder |
| `saveDashboardLayout` | PUT | `/dashboard/{id}/layout` | Builder | ✓ | builder |
| `saveDashboard` | PUT | `/dashboard/{id}/save` | Builder | ✓ | — |
| `shareDashboard` | POST | `/dashboard/{id}/share` | Builder | ✓ | — |
| `unshareDashboard` | DELETE | `/dashboard/{id}/share` | Builder | ✓ | — |
| `getDashboardPermissions` | GET | `/dashboard/{id}/permissions` | Viewer | ✓ | — |
| `checkDashboardNameExists` | GET | `/dashboard/validator/name/{name}` | Viewer | ✓ | osos-create-dashboard |
| `getRequiredDatasets` | POST | `/dashboard/required-datasets` | Viewer | ✓ | — |
| `publishDashboard` | POST | `/dashboard/{id}/publish` | Builder | ✓ | builder (Publish) |
| `rollbackDashboard` | POST | `/dashboard/{id}/rollback` | Builder | ✓ | — |
| `listDashboardVersions` | GET | `/dashboard/{id}/versions` | Viewer | ✓ | — |
| `compareDashboardVersions` | GET | `/dashboard/{id}/versions/compare` | Viewer | ✓ | — |
| `getAssignedFilters` | GET | `/dashboard/{id}/assigned-filters` | Viewer | ✓ | builder |
| `saveAssignedFilters` | PUT | `/dashboard/{id}/assigned-filters` | Builder | ✓ | builder |

### Widgets

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listChartTemplates` | GET | `/dashboard/charttemplates` | Viewer | ✓ | builder (widget library) |
| `getWidgetDataBatch` | POST | `/dashboard/widgets/data` | Viewer | ✓ | — |
| `addWidget` | POST | `/dashboard/widgets` | Builder | ✓ | builder |
| `updateWidget` | PUT | `/dashboard/widgets/{id}` | Builder | ✓ | builder |
| `deleteWidget` | DELETE | `/dashboard/widgets/{id}` | Builder | ✓ | builder |
| `getWidgetData` | POST | `/dashboard/widgets/{id}/data` | Viewer | ✓ | viewer, builder |
| `drillDownWidget` | POST | `/dashboard/widgets/{id}/drilldown` | Viewer | ✓ | viewer |
| `getWidgetDrillableFields` | GET | `/dashboard/widgets/{id}/drillable-fields` | Viewer | ✓ | viewer |
| `getWidgetHierarchyFieldMap` | GET | `/dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | Viewer | ✓ | builder, viewer (hierarchy drill) |
| `crossDrillDownWidget` | POST | `/dashboard/widgets/{id}/crossdrilldown` | Viewer | ✓ | viewer |

### Export

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `createExport` | POST | `/dashboard/{id}/exports` | Viewer | ✓ | viewer (Export) |
| `listMyExports` | GET | `/dashboard/exports` | Viewer | ✓ | viewer (export tray) |
| `getExport` | GET | `/dashboard/exports/{jobId}` | Viewer | ✓ | viewer (export tray) |
| `downloadExport` | GET | `/dashboard/exports/{jobId}/download` | Viewer | ✓ | viewer (export tray) |
| `dismissExport` | DELETE | `/dashboard/exports/{jobId}` | Viewer | ✓ | viewer (export tray) |

### Access

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `getPrincipalAccess` | GET | `/dashboard-access/{principalType}/{principalId}` | DatasetAdmin | ✓ | Access page (6.6) |
| `savePrincipalAccess` | PUT | `/dashboard-access/{principalType}/{principalId}` | DatasetAdmin | ✓ | Access page (6.6) |
| `getDatasetAccess` | GET | `/dashboard-datasets/{id}/access` | Viewer | ✓ | — |
| `saveDatasetAccess` | PUT | `/dashboard-datasets/{id}/access` | DatasetAdmin | ✓ | — |

### Hub/lists

| Java method | Method | Path | Capability | Module | Used by |
| --- | --- | --- | --- | --- | --- |
| `listPublishedDashboards` | GET | `/dashboard` | Viewer | ✓ | Your page (optional published list) |
| `getInsightHub` | GET | `/dashboard/hub` | Viewer | ✓ | Your page (6.1) |
| `listAllDashboards` | GET | `/dashboard/all` | Viewer | ✓ | Your page (6.2), Access page |
| `listActiveDashboards` | GET | `/dashboard/active` | Viewer | ✓ | — |
| `getDashboardsByIds` | GET | `/dashboard/ids` | Viewer | ✓ | — |

---

## 10. Errors and troubleshooting

| Status | Meaning | What to check |
| --- | --- | --- |
| `401` from your route | `currentUser` returned `null` | Is the user signed in? Does the bridge send cookies (`credentials: 'same-origin'`)? |
| `401` from Dashboard | Token problem | Client id and secret, Dashboard URL. The library already renews and retries once. |
| `403` "Your role does not allow this action (X)" | Capability X is missing | Add X to `capabilities` in `DashboardUser`. Remember `Viewer` for reads. |
| `403` "You do not have access to this dashboard / dataset" | No grant | Grant it on the Access page (6.6). Check the role name spelling and case. |
| `403` licence message | The licence does not include the feature | Ask OSOS. |
| `400` `UnknownModule` | `X-Dashboard-Module` is not a seeded module | Seed modules (`PUT /modules`) or fix `window.ososModule`. |
| `400` with `errors` | Validation | Show the message to the user. |
| `502` "Dashboard service is not reachable" | Your back end cannot reach Dashboard.Web | `base-url`, network, firewall. |
| Export download is an empty or broken file | The bridge parsed the file as JSON | Keep the `/download` rule in the bridge (3.2). |
| A screen shows no styles in a dialog | Styles not loaded | Load `styles.css` before `main.js`; serve `media/` and `assets/`. |

## 11. Checklist

- [ ] Dependency `om.osos:osos-dashboard-host:1.1.0` added; `base-url`, `client-id`, `client-secret` come from environment or a secret store.
- [ ] `OsosDashboardUserProvider` returns the real user id, role names, capabilities and tenant id.
- [ ] `/osos-dashboard/api/**` requires login.
- [ ] `@osos/dashboard-js` files are served; `styles.css` and `main.js` are on the Dashboard pages.
- [ ] The bridge is on every Dashboard page and keeps the `/download` and empty-body rules.
- [ ] Your list pages: Insight Hub, Dashboards, Datasets, Data connections, Filters, Hierarchies, Access.
- [ ] Your endpoint returns your roles and users for the Access and Data connections pages, with the same ids as in `DashboardUser`.
- [ ] Tested: a viewer with role `Sales` sees only dashboards granted to `Sales`, and a user of another tenant sees none of them.

## 12. More

- Library README (all properties, Option A, method reference): `README.md` in the library.
- Full endpoint catalog with request and response bodies: `catalog/ENDPOINTS.md`.
- Sample Spring Boot app: `sample-app/`.
- Questions: the OSOS Dashboard team.
