## Summary

A Java or PHP product can run the complete OSOS Dashboard inside its own screens: connect its database, build datasets, design dashboards with widgets, publish them and show them in an Insight Hub. The product keeps its own login, users, roles and tenants. A working proof of concept with a Java host and a PHP host shows every step.

| Topic | Decision or fact |
| --- | --- |
| Front end | Two packages with the same screens: `@osos/dashboard` (npm, Angular 21) and `@osos/dashboard-js` (BundleJs Web Components for any page: JSP, Thymeleaf, PHP, Angular 5/13, React). |
| Back end | Two libraries: Java `om.osos:osos-dashboard-host` and PHP `osos/dashboard-host`. Each has a ready proxy and one method for every one of the 107 service endpoints. |
| Integration options | Option B: one proxy route, no code per call. Option A: the product writes its own endpoints and calls the library methods where it needs its own rules. Both can be mixed. A product may also answer a screen from its own data. |
| Service | Try everything on the OSOS sample host. To go live, the product's DevOps team hosts the OSOS Dashboard service (Dashboard.Web) in its own pipeline and points the library at it. |
| Security | The browser never calls the service. Secrets and tokens stay in the product back end. Data is separated per tenant; queries to product databases are read-only. |
| Offline | Runs fully inside a closed network: every font, icon, chart and text is in the packages; the service is hosted on your own network. |
| Language and look | Inject your own translation file (any language, right-to-left included) and your own colours and fonts through CSS variables. No code change. |
| Proof | A Java host and a PHP host run the full flow: data connection, dataset, widgets, publish, Insight Hub. |

## Getting started

A product team goes live in this order:

1. Ask the OSOS Dashboard team for the client id and client secret for your product; store the secret in your secret store.
2. Decide your tenant id per user (or none, for a single-tenant product) and the capabilities per kind of user (see Access).
3. Add the back-end library and its settings, write the user provider, protect the route (Back end setup).
4. Add the front-end package: `@osos/dashboard` for Angular 21, `@osos/dashboard-js` with the bridge for any other front end (Front end setup).
5. Build your four pages: Data connections, Datasets, Dashboards, Insight Hub (Screens and the full flow).
6. Add a read-only database user for each data connection, connect, build a dataset and a dashboard, publish, and grant it to a role.
7. Add Option A endpoints only where a product rule needs them (API reference).

Run the POC first: it shows every step with working Java and PHP code.

## How it works

{{diagram:how}}

The browser never calls the OSOS Dashboard service. Every call goes to the product back end. There the `osos-dashboard-host` library gets a Dashboard token for the signed-in user (server to server, with the product's client id and secret), adds it to the call and forwards it.

- The client secret and the Dashboard tokens never reach the browser.
- Each call runs as the signed-in product user: their user id, roles, capabilities and tenant.
- The product database is added once as a data connection. The OSOS Dashboard service queries it, so it must be reachable from the service.

## Integration options

Every OSOS screen works with every option. The options differ only in where a screen's call goes inside the product back end. A product can mix them per call.

| | Option B · Proxy | Option A · Own endpoints | Own data (no service) |
| --- | --- | --- | --- |
| How a call travels | Screen → product proxy route `/osos-dashboard/api/v1/embed/**` → OSOS Dashboard service | Screen → product endpoint (for example `/my-api/hub`) → library method (for example `client.getInsightHub(...)`) → OSOS Dashboard service | Screen → product endpoint → product's own data |
| Product code | none per call; the library provides the route | one endpoint per call that needs product rules | one endpoint per call the screen makes |
| Who builds the request body | the OSOS screen | the OSOS screen; the endpoint may change it | the OSOS screen |
| What the product team must know | nothing about request bodies | the method to call (API reference) | the JSON shape the screen expects (JSON formats) |
| Use it for | the full Dashboard with the least work | audit, validation, renaming, filtering, extra values on chosen calls | numbers that must come from product logic, not from a dataset |

Recommended start: **Option B for everything, Option A only where a real product rule exists.** The POC names the three combinations Way 1 (Option B only), Way 2 (Option A for the Insight Hub list and New dashboard, Option B for the rest) and Way 3 (own data).

## Front-end packages: npm and BundleJs

The same OSOS screens ship in two forms. A product picks the one that fits its front end; the back end is the same for both.

| | `@osos/dashboard` (npm) | `@osos/dashboard-js` (BundleJs) |
| --- | --- | --- |
| What it is | Angular 21 components and services | Web Components (custom elements such as `<osos-dashboard-viewer>`), Angular bundled inside |
| Fits | products built with Angular 21 | any page: JSP, Thymeleaf, PHP, plain HTML, Angular 5/13, React, Vue |
| Install | `npm install @osos/dashboard` plus its peer packages (`@osos/core`, `@osos/shared-components`, `@osos/shared-directives`, `@ngx-translate/core`, `@rx-angular/state`, `@microsoft/signalr`) | copy the package files (`main.js`, `chunk-*.js`, `styles.css`, `media/`, `assets/`) to a static folder; load `styles.css` and `main.js` |
| How calls leave the screen | Angular `HttpClient` to the product back end (`provideOsosDashboardEmbed({ baseUrl, getToken, getModule })`) | an `osos-request` event that a small page script (the bridge) sends to the product back end |
| Screens | dataset, filter and hierarchy forms; dashboard builder and viewer; create-dashboard dialog; data connections; access | the same screens as elements |

Both packages contain no list pages: the product shows its own lists and opens a screen by id. Both keep their styles inside the Dashboard area (`.osos-dashboard`) and follow the product's colours and fonts through CSS variables. Both load nothing from the internet.

## Packages and distribution

| Package | For | Get it from |
| --- | --- | --- |
| `@osos/dashboard` 21.1.0 | Angular 21 front ends | Nexus npm `npm-hosted` |
| `@osos/dashboard-js` 21.1.0 | any front end (copy its files to the product's static folder) | Nexus npm `npm-hosted` |
| `om.osos:osos-dashboard-host` (Java, includes the proxy) | Spring Boot 3, Java 17+ | Nexus Maven `maven-releases` |
| `osos/dashboard-host` (PHP, includes the proxy) | PHP 8.2+, Laravel or plain PHP | zip from the OSOS Dashboard team, installed with Composer |
| `osos-dashboard-en-US.json` | the list of text keys to translate | delivered with the packages |
| OSOS Dashboard service | everything | the OSOS sample host to try; production hosted by your DevOps (Hosting the service) |

The proxy is not a separate download: it is part of each back-end library (Java auto-configuration; PHP `PlainPhpProxy` or the Laravel route).

```bash
# front end, Angular 21 (npm)
npm install @osos/dashboard --registry <your Nexus npm-hosted URL>

# front end, any framework (BundleJs): download, then copy package/* to your static folder
npm pack @osos/dashboard-js --registry <your Nexus npm-hosted URL>

# Java back end (pom.xml, repository <your Nexus maven-releases URL>)
#   <groupId>om.osos</groupId> <artifactId>osos-dashboard-host</artifactId>

# PHP back end (zip in artifacts/, composer.json repository type "artifact")
composer require osos/dashboard-host
```

What the OSOS Dashboard team gives each product privately: the client id and the client secret. The secret goes into an environment variable or secret store of the product back end, never into Git, a ticket, a chat or the browser. Each product passes its own `tenantId` per user.

## Hosting the service

The service runs in two places. Nothing in the product changes between them except the service address and credentials.

| | Sample host (try it) | Your own host (go live) |
| --- | --- | --- |
| Address | `https://osos-dashboard-sis.gears-int.com` | your URL, for example `https://dashboard.your-product.com` |
| Who runs it | OSOS | your DevOps team, in your pipeline and infrastructure |
| Use it for | evaluation, development, integration testing, the POC | production and your own test environments |
| Your data | your test tenant on a shared service | your own service and your own Dashboard database |
| Credentials | client id and secret from the OSOS Dashboard team | your licence from the OSOS Dashboard team, your own keys |

Go-live steps for your DevOps team:

1. Build the image from the OSOS repository: `docker build -f Dashboard.Web/Dockerfile -t osos-dashboard-web:<version> .` (or `dotnet publish Dashboard.Web/Dashboard.Web.csproj -c Release`).
2. Give it a database: PostgreSQL, SQL Server or MySQL (`DatabaseSettings__Provider`). The service creates and upgrades its own tables on start.
3. Set the environment, secrets from your secret store (table below).
4. Check `GET /health`: HTTP 200 with `"status": "Healthy"` (database and licence checked).
5. Point the product library at it: `osos.dashboard.base-url` (Java) or `OSOS_DASHBOARD_URL` (PHP), with the client id and secret of your licence.

| Setting | Value |
| --- | --- |
| `Hosting__Mode` | `Shared` (one service for all your tenants) |
| `DatabaseSettings__*` | your Dashboard database |
| `Dashboard__Embed__SigningKey` | your own random key, base64, 32+ bytes |
| `Connectors__SecretKey` | your own random key, base64, 32 bytes (encrypts data-connection passwords) |
| `Dashboard__Licence__PublicKey`, `Dashboard__Licence__EncryptDecryptKey`, `Dashboard__Licence__Licences__0` | from the OSOS Dashboard team |
| `StorageSettings__*` | object storage (MinIO) for export files |

The service must reach the product databases you add as data connections, and the product back end must reach the service. Browsers never reach it.

## Back end setup

The back end needs three things: the library, the settings, and one piece of code that says who the signed-in user is. With that, Option B already works for every screen.

### Java (Spring Boot 3)

```yaml
osos:
  dashboard:
    base-url: https://osos-dashboard-sis.gears-int.com
    client-id: ${OSOS_DASHBOARD_CLIENT_ID}
    client-secret: ${OSOS_DASHBOARD_CLIENT_SECRET}
    route-prefix: /osos-dashboard/api/v1/embed
    proxy-enabled: true
```

```java
@Component
public class MyDashboardUserProvider implements OsosDashboardUserProvider {
    @Override
    public DashboardUser currentUser(HttpServletRequest request) {
        AppUser user = mySession(request);          // your own login
        if (user == null) return null;              // the proxy answers 401
        return new DashboardUser(
                user.getId(),                       // your user id
                user.getEmail(),
                user.getFullName(),
                user.getRoleNames(),                // your role names, e.g. ["Sales"]
                List.of("Viewer", "Builder"),       // capabilities (see Access)
                user.getTenantCode(),               // your tenant id, or null
                Map.of("region", List.of("North")));// row-rule values (optional)
    }
}
```

Protect `/osos-dashboard/**` with your normal login (Spring Security).

### PHP (Laravel or plain PHP)

Set `OSOS_DASHBOARD_URL`, `OSOS_DASHBOARD_CLIENT_ID`, `OSOS_DASHBOARD_CLIENT_SECRET` (on Windows PHP also `OSOS_DASHBOARD_CA_BUNDLE`), then route `/osos-dashboard/api/v1/embed/*` to the proxy:

```php
$connection = new DashboardConnection(Config::fromEnvironment(), new SessionTokenCache());

PlainPhpProxy::run($connection->proxy(), static fn (): ?DashboardUser =>
    isset($_SESSION['user']) ? new DashboardUser(
        id: (string) $_SESSION['user']['id'],
        email: $_SESSION['user']['email'],
        fullName: $_SESSION['user']['name'],
        roles: $_SESSION['user']['roles'],
        capabilities: ['Viewer', 'Builder'],
        tenantId: $_SESSION['user']['tenant'],
        attributes: ['region' => ['North']],
    ) : null);
```

Laravel: register `OsosDashboardServiceProvider` and implement `DashboardUserResolver`; the route is added for you. Check it with `GET /osos-dashboard/api/v1/embed/me/capabilities` on your own back end.

## Front end setup

The OSOS screens never call a URL. Each call leaves the screen as an `osos-request` event; one small script on the page (the bridge) sends it to the product back end and hands the answer back.

```html
<link rel="stylesheet" href="/osos-dashboard/styles.css">
<script type="module" src="/osos-dashboard/main.js"></script>
```

```js
document.addEventListener('osos-request', async e => {
  const { method, path, body, reply, fail } = e.detail;
  const r = await fetch('/osos-dashboard/api/v1/embed' + path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-Dashboard-Module': 'SALES' },
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!r.ok) return fail({ status: r.status, error: await r.json().catch(() => null) });
  if (path.split('?')[0].endsWith('/download')) return reply(r);   // export file
  const text = await r.text();
  reply(text ? JSON.parse(text) : null);                          // 204 gives null
});
```

| Element | Use | Inputs | Events |
| --- | --- | --- | --- |
| `osos-data-sources` | data connections: add (`openDialog()`), edit, test, share, delete | properties `dataSources`, `features`, `isLoading`, `testingId` | `connectorRequest`, `saved`, `testConnection`, `deleteDataSource` |
| `osos-dataset-form` | create, edit, view a dataset | `dataset-id`, `mode` (`create`, `update`, `view`) | `saved`, `cancelled`, `failed` |
| `osos-create-dashboard` | the New dashboard dialog | none | `created` (new id), `cancelled` |
| `osos-dashboard-builder` | widgets, layout, filter bar, Save and publish | `dashboard-id`; property `dashboardMode = 2` (edit) | `closed`, `previewRequested`, `cloned` |
| `osos-dashboard-viewer` | open a published dashboard: data, drill, filters, export | `dashboard-id` | none |
| `osos-filter-form`, `osos-hierarchy-form` | filters and hierarchies | `filter-id` / `hierarchy-id`, `mode` | `saved`, `cancelled`, `failed` |
| `osos-access` | grant dashboards and datasets to your roles and users | properties `principals`, `access`, `loading` | `principalSelected`, `save`, option requests |

Before adding an element or listening to its events, wait for `customElements.whenDefined('osos-...')`; set the builder mode as the property `dashboardMode`. Angular 21 products can use `@osos/dashboard` instead: the same screens as Angular components, with `provideOsosDashboardEmbed({ baseUrl, getToken, getModule })` pointing at the product back end.

## Works without internet

The OSOS Dashboard runs completely inside a closed network. Nothing is downloaded from the internet at install time or at run time.

| Part | What makes it work offline |
| --- | --- |
| Screens (npm and BundleJs) | Everything is inside the package: application code, charts, icon fonts (Material Icons, Material Symbols), the Poppins font, styles and English texts. Pages need no CDN. |
| Install | From your internal Nexus (npm and Maven) or from the package files and zip handed over by the OSOS Dashboard team. |
| OSOS Dashboard service | Hosted on your own network by your DevOps team. Your back end and your databases are the only things that talk to it. |
| Export files | Kept in your own object storage (MinIO) on your network. |

## Your language and your look

### Language

- English is built in. Add any other language (for example Arabic) with your own translation file. Keys you leave out stay in English, so you can translate step by step.
- The list of keys to translate is `osos-dashboard-en-US.json` (2,538 keys), delivered with the packages. Keys are flat, for example `"translate.common.actionbutton.apply": "Apply"`; translate the values and keep the keys.
- **Angular (npm):** load your file with ngx-translate as usual. Your keys win over the built-in ones.
- **BundleJs:** give the file before `main.js` loads.
- Right-to-left: set `dir="rtl"` on `<html>` or on the element.

```html
<script>
  window.OsosDashboardElementsOptions = {
    language: 'ar-OM',
    translations: { 'ar-OM': myArabicJson }   // same keys as osos-dashboard-en-US.json
  };
</script>
<script type="module" src="/osos-dashboard/main.js"></script>
```

### Look

| Variable | Used for | Default |
| --- | --- | --- |
| `--osos-primary` | buttons, links, active tabs, selected states | `#003366` |
| `--osos-primary-dark` | hover and pressed states | `#002e5d` |
| `--osos-on-primary` | text on primary surfaces | `#ffffff` |
| `--osos-accent` | accent text and indicators | primary |
| `--osos-font-family` | every text | `'Poppins', sans-serif` |
| `--osos-font-size` | base text size (all sizes scale from it) | `11px` |
| `--osos-text`, `--osos-text-secondary`, `--osos-text-muted` | main, secondary and hint text | OSOS greys |
| `--osos-background`, `--osos-surface`, `--osos-border` | page, cards and dialogs, dividers | white and OSOS greys |
| `--osos-radius-sm`, `--osos-radius-md`, `--osos-radius-lg`, `--osos-radius-pill` | corners | `4px`, `20px`, `25px`, `100px` |

```css
:root {
  --osos-primary: #2563eb;
  --osos-font-family: 'Segoe UI', Arial, sans-serif;
  --osos-font-size: 13px;
  --osos-radius-md: 8px;
}
```

`data-theme="custom"` derives every shade from `--osos-primary`; `data-mode="dark"` turns on dark mode; `injectStyles: false` lets you ship your own stylesheet. The OSOS styles apply only inside the Dashboard area: your page, fonts, buttons and tables are never changed.

## Screens and the full flow

{{diagram:flow}}

1. **Data connections**: add the product database (PostgreSQL, SQL Server or MySQL), test it, choose who may use it.
2. **Datasets**: pick the connection, write SQL or use the query designer, detect and name the fields, save.
3. **Dashboards**: New, then in the builder add widgets on the dataset, arrange them, add the filter bar, **Save ▾ → Save and publish**.
4. **Insight Hub**: the list of published dashboards the user may see; a click opens the viewer (data, drill down, filters, export).

A new dashboard is a draft. It appears in the Insight Hub only after Save and publish, and only for users who own it or have a grant.

## Access: roles, users, tenants

The product keeps its own users and roles. The OSOS Dashboard stores only the grants, keyed by the product's role names and user ids. Nothing needs to be synced: the user's roles travel in each Dashboard token.

| Capability | Gives | Typical user |
| --- | --- | --- |
| `Viewer` | open screens, Insight Hub, view, drill down, export | everyone (always include it: every read needs it) |
| `Builder` | create, edit, clone, delete, publish dashboards; widgets; filters | dashboard designers |
| `DatasetAdmin` | datasets, hierarchies, metrics, the Access page, see data connections | data designers |
| `ConnectionAdmin` | create, change and delete data connections | IT / connection admin |
| `TenantAdmin` | everything, and grants on every dashboard of the tenant | product admin |

- A user sees a published dashboard when they own it, or have a grant for their user id or one of their roles, with the View bit.
- Each widget also needs Use on its dataset for that user or role. Export needs the Export bit.
- Grants are given on the Access page (`osos-access`). Role names match exactly, including case.
- Tenants: the product sends its own `tenantId` for each user. Users of different tenants never see each other's dashboards, datasets, filters, data connections or grants.

## Data security

The design keeps three things out of the browser (the service address, the client secret, the Dashboard token), keeps each tenant's data apart, and only ever reads product databases.

| Area | Control |
| --- | --- |
| Browser exposure | The browser calls only the product back end. The proxy forwards method, path, query, body, `Content-Type`, `Accept` and `X-Dashboard-Module`; it never forwards the browser's `Authorization`, cookies or any other header. |
| Product to service | Server to server over HTTPS with a client id and client secret. The service keeps only a SHA-256 hash of the secret and compares it in constant time. The licence is RSA-signed. |
| User token | Short-lived signed token (HMAC-SHA256, 15 minutes by default) per user and tenant, requested by the library, cached and renewed in the back end. |
| Permissions | Two gates on every call: the capability for the action, then the grant on the dashboard or dataset. Datasets are deny-by-default. |
| Row and column security | A dataset grant can carry a row rule (a column matched to values from the user's token, for example branch ids) and hidden columns. |
| Tenant separation | The tenant comes only from the token. Every tenant table carries the tenant id; every query is filtered on it and every insert is stamped with it. |
| Product database passwords | Encrypted at rest with AES-256-GCM; never returned by any call. Who may use a data connection is set per user or role. |
| Queries to product databases | Every statement is checked to be one `SELECT` or `WITH` statement, then run in a read-only transaction (PostgreSQL, MySQL) or a transaction that is always rolled back (SQL Server), with a timeout and row limit. Error messages are cleaned of host, user name and password. |
| Export files | Stored per tenant and kept 24 hours; downloadable only by the user who requested them. |
| Abuse limits | Defaults: 60 token requests per minute per caller, 600 calls per minute per user, 3,000 per minute per tenant. |
| Audit | Changes, dashboard views, export starts and downloads are written to the service audit log with tenant, user and time. |
| Kill switch | A tenant can be disabled at once; every call and token request for it is then refused. |

What each product team must do:

1. Keep the client secret in an environment variable or secret store; never in Git, tickets, chat, logs or the browser.
2. Protect the proxy route and your own Dashboard endpoints with the product login.
3. Send the user's real roles and only the capabilities that user should have; give `TenantAdmin` to admins only.
4. Give each data connection a database user with read-only rights on the tables it needs.
5. Never log request bodies of data-connection calls: they contain the database password.
6. Use HTTPS between the browser and the product, and between the product and the service.

## The POC

One page, served by a Java host (Spring Boot 3) and by a PHP host (plain PHP 8.3), both on the OSOS sample host. A switch at the top picks Way 1, 2 or 3; a menu holds the pages of the full flow; a panel at the bottom lists every call and where it went.

| File | Shows |
| --- | --- |
| `java/.../PocUserProvider.java`, `php/router.php` `currentUser()` | the signed-in user |
| `application.yml` (`proxy-enabled: true`), `PlainPhpProxy::run` | Option B: the proxy |
| `java/.../InsightHubController.java`, the Way 2 block of `router.php` | Option A: product endpoints with own logic |
| `java/.../OwnDataController.java`, `php/own-data.php`, `own-data/*.json` | own data in the OSOS JSON shape |
| `web/poc.js` | the page: menu, lists, elements, bridge |

```bash
# Java
cd host-samples/java && mvn package -DskipTests
OSOS_DASHBOARD_CLIENT_ID=<client-id> OSOS_DASHBOARD_CLIENT_SECRET=<secret> \
POC_WEB_ROOT=../web POC_OWN_DATA=../own-data java -jar target/osos-dashboard-poc-1.0.0.jar

# PHP
cd host-samples/php
OSOS_DASHBOARD_URL=https://osos-dashboard-sis.gears-int.com OSOS_DASHBOARD_CLIENT_ID=<client-id> \
OSOS_DASHBOARD_CLIENT_SECRET=<secret> php -S localhost:8086 router.php
```

## Let an AI assistant do it

Antigravity, Cursor, Claude Code, Copilot, Windsurf, Codex and Gemini CLI can do the whole integration with the OSOS Dashboard AI kit. See [AI assistant kit](#ai-kit).
