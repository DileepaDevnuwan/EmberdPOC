# OSOS Dashboard host sample: Java and PHP

A Java (Spring Boot) host and a PHP host that embed the full OSOS Dashboard with the BundleJs package `@osos/dashboard-js` 21.1.0. Both serve the same page (`web/`) and expose the same back-end paths, so a Java or PHP team sees the whole product working in its own stack.

The page has:

- a header with the **demo user switch**, the **module** (SALES / HR), the **language** toggle (English / العربية) and the **theme** toggle;
- the **way switch** (Way 1, 2, 3);
- the **menu**, the same page set as the ERP "Dashboard Configuration" menu plus the Insight Hub and the Access page, filtered by the user's capabilities;
- a "Calls made by this page" panel that shows every call and where it goes. Passwords, secrets, tokens and keys are always shown as `***`.

OSOS Dashboard service: `https://osos-dashboard-sis.gears-int.com` (Shared mode, modules SALES and HR). The browser never calls it; only the host back end does, through the library.

## Pages

| Menu (ERP name) | What the host shows | OSOS element | Calls (Way 1, all through the host proxy `/osos-dashboard/api/v1/embed`) |
| --- | --- | --- | --- |
| Insight Hub | Published dashboards as cards, one section per module (SALES, HR, GLOBAL), search. A card opens the viewer, with Export. | `osos-dashboard-viewer` (`dashboard-id`) | `GET /dashboard/hub?moduleCode=…` per module (header `X-Dashboard-Module` = that module); viewer: chart templates, dashboard, assigned filters, exports, widget data |
| Dashboard | Host list with search, paging, state (Draft / Published vN / unpublished changes), Edit, View, Delete with in-row confirm. **Add Dashboard** opens the OSOS dialog, then the builder. Publish in the builder: Save ▾ → "Save & Publish". | `osos-create-dashboard` (events `created`, `cancelled`), `osos-dashboard-builder` (`dashboard-id`, property `dashboardMode = 2`), `osos-dashboard-viewer` | `GET /dashboard/all`, `DELETE /dashboard/{id}`; builder: widgets, layout, `PUT /dashboard/{id}`, `POST /dashboard/{id}/publish` |
| Dataset | Host list + **Add Dataset**, View, Edit, Delete | `osos-dataset-form` (`dataset-id`, `mode` create/view/update) | `GET /dashboard-datasets`, `DELETE /dashboard-datasets/{id}`; form: `/dashboard-datasets/save`, detect fields, data-source calls |
| Hierarchy | Host list + **Add Hierarchy**, View, Edit, Delete | `osos-hierarchy-form` (`hierarchy-id`, `mode`) | `GET /dashboard/semantic/hierarchies`, `DELETE /dashboard/semantic/hierarchies/{id}` |
| Filtering | Host list + **Add Filter**, View, Edit, Delete | `osos-filter-form` (`filter-id`, `mode`) | `GET /dashboard-filters`, `DELETE /dashboard-filters/{id}` |
| Data Sources | **Add data source** (host button → `openDialog()`), test, edit, permissions (with the host's roles and users), delete | `osos-data-sources` (`dataSources`, `features`, `isLoading`, `testingId`; events `connectorRequest`, `saved`, `testConnection`, `deleteDataSource`) | `/data-sources/*`, `/data-source-queries/*`; the permission pickers call the host's `GET /my-api/roles-and-users` |
| Dashboard Access | Grant dashboards and datasets to the host's own roles and users; optional host row rule | `osos-access` (`principals`, `access`, `loading`; events `principalSelected`, `save`, `dashboardOptionsRequest`, `datasetOptionsRequest`, `datasetFieldsRequest`) | `GET /me/capabilities`, `GET`/`PUT /dashboard-access/{Role\|User}/{id}`, `GET /dashboard/all` (only owned dashboards unless TenantAdmin), `GET /dashboard-datasets`, `GET /dashboard-datasets/{id}` (fields); principals from `GET /my-api/roles-and-users` |

Every list page has search (`$filter=contains(tolower(name),'…')`), paging (`$top`/`$skip`, 10 rows) and Delete with a small in-row "Delete "x"? Yes, delete / Cancel". Data Sources deletes after the element's own confirm dialog. Errors and results show in a notice bar on the page, never in `alert`.

## The three ways

| Way | Request from the page goes to | Data comes from | Pages |
| --- | --- | --- | --- |
| **1. Direct** | the host proxy `/osos-dashboard/api/v1/embed/**` → OSOS Dashboard service | OSOS Dashboard service | all |
| **2. Host endpoint + logic (A + B)** | **A:** Insight Hub list → `GET /my-api/hub?module=` (host adds "· Java" / "· PHP" to each name) and Add Dashboard → `POST /my-api/dashboards` (host makes the code and name). **B:** everything else → the proxy | OSOS Dashboard service, changed by the host where it wants | all |
| **3. Host data only (JSON)** | the host's own endpoints `/my-api/own/...` | the host's own JSON (`own-data/`) in the shape the OSOS elements expect | Insight Hub and viewer only |

Way 3: to open a dashboard the viewer makes five calls; the host answers each one:

| Viewer call | Way 3 host endpoint |
| --- | --- |
| `GET /dashboard/charttemplates` | `GET /my-api/own/chart-templates` |
| `GET /dashboard/{id}?editMode=false` | `GET /my-api/own/dashboards/{id}` |
| `GET /dashboard/{id}/assigned-filters` | `GET /my-api/own/dashboards/{id}/filters` |
| `GET /dashboard/exports` | `GET /my-api/own/exports` |
| `POST /dashboard/widgets/{widgetId}/data` | `POST /my-api/own/widgets/{widgetId}/data` |

## Demo users

The host keeps the chosen user in its own session (Java `HttpSession`, PHP `$_SESSION`). `PocUserProvider` (Java) and `currentUser()` (PHP) read it; the library puts it into the Dashboard token. The tenant is always `poc-java` / `poc-php`.

| User (Java id / PHP id) | Roles | Capabilities | Attributes | Menu |
| --- | --- | --- | --- | --- |
| Admin (`java-admin` / `php-admin`) | `Admin` | `TenantAdmin` | | everything |
| Designer (`java-designer` / `php-designer`) | `Designer` | `Viewer`, `Builder`, `DatasetAdmin` | | everything; Data Sources without "Add" (adding needs `ConnectionAdmin`) |
| Sales viewer (`java-sales` / `php-sales`) | `Sales` | `Viewer` | `region: ["North"]` | Insight Hub |
| HR viewer (`java-hr` / `php-hr`) | `HR` | `Viewer` | | Insight Hub |

Menu rule (same as the service: capabilities are not hierarchical, `TenantAdmin` passes everything): Insight Hub needs `Viewer`; Dashboard and Filtering need `Builder`; Dataset, Hierarchy, Data Sources and Dashboard Access need `DatasetAdmin`.

**Row rule example.** The Sales viewer's token carries `attributes: { region: ["North"] }` (Java `DashboardUser` 7th component, PHP `DashboardUser` `attributes`). On the Access page, open "Host row rule", type a dataset column (for example `Region`) and save: the host adds `rowRuleColumn` = that column and `rowRuleAttribute` = `region` to every dataset grant it saves, so that user only sees rows whose column is one of his `region` values. This needs the RowSecurity licence feature on the service.

## Role-based demo script

1. Open the host, user **Admin**, Way 1, module SALES.
2. **Data Sources** → **Add data source** → PostgreSQL → Next → fill server, database, user, password → **Test connection** (the service's answer shows in the dialog) → **Save data source**. The call log shows `"password":"***"`. Row icons: test, edit, **permissions** (pick the host's roles and users), delete.
3. **Dataset** → **Add Dataset** → choose the data source, write the query, detect fields, save.
4. **Dashboard** → **Add Dashboard** → fill Code, Name, Module = Sales → Save. The builder opens.
5. In the builder add a widget from the Widget Library, choose the dataset, map the fields, save the widget (disk icon), then **Save ▾ → Save & Publish**. Back in the list the state is "Published v1".
6. **Dashboard Access** → Roles → **Sales** → Dashboards tab → **Add Dashboard** → pick the new dashboard → Save in the picker. Datasets tab → **Add Dataset** → pick the dataset (Use). Optional: "Host row rule" column `Region`. Press **Save**. The notice says "Access of role "Sales" saved".
7. Switch the user to **Sales viewer**: the page reloads, the menu shows only the Insight Hub, and the hub shows the dashboard under SALES. Open it: the viewer with Export.
8. Switch to **HR viewer**: "No published dashboards you can see in this module."
9. Switch the way to **Way 2**: the hub names now end with "· Java" / "· PHP" (host logic). **Way 3**: the hub and viewer come from the host's own JSON, no service call.

## Language and theme

- **العربية / English** reloads the page with `?lang=ar`. `web/app/boot.js` runs before the bundle: it loads `web/i18n/ar-OM.json` (about 100 keys from `osos-dashboard-en-US.json`: common buttons, data source dialog, Add Dashboard dialog, builder panels, Access page), sets `window.OsosDashboardElementsOptions = { language: 'ar-OM', translations: { 'ar-OM': … } }`, sets `dir="rtl"`, and only then loads `/osos-dashboard/main.js`. The bundle reads these options once, when it loads, so a language change needs a reload. Keys left out keep the English text. The host's own labels are in `web/app/host-text.js`.
- **Host theme / OSOS theme** toggles the class `host-theme` and `data-theme="custom"` on `<html>`. `poc.css` then sets `--osos-primary`, `--osos-primary-dark`, `--osos-accent`, `--osos-font-family` and `--osos-radius-md`; the elements pick them up. The choice is remembered in `localStorage`.

## Files

```
web/            shared page (identical for Java and PHP)
  index.html    header, way switch, menu, page, call log
  poc.css       host styles + host theme variables
  app/boot.js   language options, then loads the bundle
  app/main.js   menu by capabilities, user / module / language / theme / way switches
  app/bridge.js the osos-request bridge: proxy (Way 1, 2) or host JSON routes (Way 3)
  app/api.js    fetch helper, OData paging, call log with secret masking
  app/ui.js     DOM helper, notice bar, list page (search, paging, in-row delete confirm)
  app/pages/    hub.js, dashboards.js, config-pages.js (Dataset, Hierarchy, Filtering), connections.js, access.js
  i18n/ar-OM.json  sample Arabic texts for the elements
  osos-dashboard/  BundleJs @osos/dashboard-js 21.1.0 (package/* of the npm tgz)
own-data/       Way 3 data: dashboards.json, sales.json, chart-templates.json
java/           Spring Boot 3 + om.osos:osos-dashboard-host:1.1.0 → http://localhost:8085, tenant "poc-java"
  DemoUsers.java          the four demo users
  PocUserProvider.java    current user from the HTTP session
  SessionController.java  GET /my-api/host, POST /my-api/session/user, GET /my-api/roles-and-users
  InsightHubController.java  Way 2: GET /my-api/hub, POST /my-api/dashboards
  OwnDataController.java  Way 3: /my-api/own/...
php/            plain PHP 8.3 + osos/dashboard-host 1.1.0 → http://localhost:8086, tenant "poc-php"
  demo-users.php   the four demo users + currentUser() from $_SESSION
  session-api.php  /my-api/host, /my-api/session/user, /my-api/roles-and-users
  router.php       static files, proxy (PlainPhpProxy), Way 2 endpoints
  own-data.php     Way 3: /my-api/own/...
```

## Things a host must know

- **Wait for the elements before you add listeners.** Load `main.js`, then `await customElements.whenDefined('osos-access')` (or listen for `osos-dashboard-ready`) before you create elements and add listeners. The bundle adds its own listener on each element that lets `reply(...)` take a Promise; if your listener runs first, `reply` gets a Promise where an Observable is expected (`n.subscribe is not a function`).
- **Set `dashboardMode` on the builder as a number** (`builder.dashboardMode = 2`). The attribute `dashboard-mode="2"` arrives as the string `'2'`, and then Save and Save & Publish do nothing.
- Capabilities are not hierarchical: send `Viewer` with `Builder` or `DatasetAdmin`.
- A viewer needs View on the dashboard **and** Use on the dataset of each widget.

## Run

The client secret comes from an environment variable only. Never commit it, never put it in a file in this folder.

Java (JDK 17, Maven):

```bash
cd host-sdk/java && mvn install -DskipTests          # library 1.1.0 into the local Maven repo (until it is on Nexus)
cd ../../host-samples/java && mvn package -DskipTests
OSOS_DASHBOARD_CLIENT_SECRET=... POC_WEB_ROOT=../web POC_OWN_DATA=../own-data java -jar target/osos-dashboard-poc-1.0.0.jar
```

PHP 8.2+ with curl:

```bash
cd host-sdk/php && composer install
cd ../../host-samples/php
OSOS_DASHBOARD_URL=https://osos-dashboard-sis.gears-int.com \
OSOS_DASHBOARD_CLIENT_ID=osos_internal_dashboard \
OSOS_DASHBOARD_CLIENT_SECRET=... \
OSOS_DASHBOARD_CA_BUNDLE=$PWD/cacert.pem \
php -S localhost:8086 router.php
```

`cacert.pem` holds public root certificates. Windows PHP has no CA bundle by default, so without it the call to the Dashboard service fails with "self-signed certificate in certificate chain". On Linux PHP, leave `OSOS_DASHBOARD_CA_BUNDLE` out.

Open http://localhost:8085 (Java) or http://localhost:8086 (PHP). Deep links: `#<way>-<page>-<module>`, for example `http://localhost:8085/#1-access-SALES`; Arabic: `http://localhost:8085/?lang=ar`.
