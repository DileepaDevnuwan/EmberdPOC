# OSOS Dashboard integration instructions

These instructions are for any AI coding assistant (Claude Code, Antigravity, Cursor, GitHub Copilot, Windsurf, Codex, Gemini CLI or a chat assistant with the repository attached). Follow them in order.

Goal: add the OSOS Dashboard (data connections, datasets, dashboards with widgets, publish, Insight Hub, access by role and user, export) to the product in this repository. The product keeps its own login, users, roles and tenants. The browser never calls the OSOS Dashboard service; every call goes through the product back end, where the `osos-dashboard-host` library (Java or PHP) adds the Dashboard token.

The integration must look and behave like the rest of the product. So the product comes first: you inspect it before you write anything.

## References

All paths are relative to this folder (`osos-dashboard-ai/`). Read only what the current step needs.

| File | Use it for |
| --- | --- |
| `references/overview.md` | options, packages, hosting, back-end and front-end setup, access, security, offline, language and theme |
| `references/implementation.md` | wiring page by page for BundleJs and npm, the three ways, the bridge script |
| `references/api-reference.md` | the Java and PHP library method for each of the 107 endpoints |
| `references/json-formats.md` | request and response JSON of every call each screen makes (Way 3, or when a product endpoint changes an answer) |
| `references/endpoints.md` | full endpoint catalog: every field, enum and example |

If the OSOS host samples (`host-samples/`) are in the workspace, use them as working examples: `java/.../PocUserProvider.java`, `InsightHubController.java`, `OwnDataController.java`, `php/router.php`, `php/own-data.php`, `web/app/bridge.js`, `web/app/pages/*.js`. Copy their patterns, never their demo users or settings.

## Rules for the whole task

- **No change before Step 0 is done and confirmed.** Do not create, edit or delete any file in the product until the inspection report is written and the developer has answered it.
- Use what the product already has: its package layout, naming, controller style, configuration files, security setup, HTTP client, UI components, menu, router, translation files and colours. Do not add a new UI library, CSS framework or state library.
- Never ask for, print, log, commit or write a secret value. Use environment variable names or the product's secret store only.
- Never log request bodies of Dashboard data-connection calls (they carry database passwords).
- Start every call with Way 1 (proxy). Add Way 2 or Way 3 only where the developer names a product rule or product data source.
- Small, reviewable changes, one concern per file, no unrelated refactors, no changes to pages that are not part of the Dashboard.

## Step 0 · Inspect the host project (mandatory)

Read the repository and fill in every row. Record the file and line where you found it. Write "not found" when it does not exist; do not guess.

| # | Area | What to find |
| --- | --- | --- |
| 1 | Build and versions | `pom.xml` / `build.gradle` (Spring Boot and Java versions), `composer.json` (PHP and Laravel versions), `package.json` (front-end framework and version), how the app is built and started |
| 2 | Back-end layout | package or folder structure, how a controller and a service are written, dependency injection style, where configuration lives (`application.yml` / `.properties`, `.env`, `config/*.php`) |
| 3 | Login | how a user signs in (session, JWT, SSO), and the exact code that returns the current user in a request (`SecurityContextHolder`, `Auth::user()`, `$_SESSION`, a custom helper) |
| 4 | User fields | where the user id, email and display name come from |
| 5 | Roles and permissions | role tables or enums, how a page or endpoint is protected today, admin roles |
| 6 | Tenant or company | whether the product is multi-company or multi-tenant, and how the current company is chosen |
| 7 | Modules | product modules or menu sections (Sales, HR...) that could become Dashboard module codes |
| 8 | Secrets | how the product reads secrets today (environment variables, vault, encrypted config) |
| 9 | Request pipeline | CSRF protection (the proxy receives POST, PUT and DELETE), CORS, context path or reverse proxy prefix, filters or middleware that log request bodies, rate limiting, response wrappers that change JSON |
| 10 | Front-end shell | layout, side menu or navigation file, router, how a new page is added |
| 11 | UI components | the table or grid, buttons, dialog, toast or message component, loading indicator, empty state used on existing list pages |
| 12 | Language | translation files and languages, how the current language is chosen, right-to-left support |
| 13 | Look | colour tokens or theme file, fonts, dark mode |
| 14 | Static files and headers | where static JS and CSS are served from, whether the build copies them, Content-Security-Policy (`script-src` for module scripts, `font-src data:`, `blob:` for downloads) |
| 15 | Offline | whether the product must run without internet (no CDN, no Google Fonts) |
| 16 | Existing OSOS work | any `osos-dashboard`, `osos-*` element or `osos-dashboard-host` code already in the repository |
| 17 | Tests and run | how tests run and how to start the app locally |

Then decide, from the findings:
- back end: Java (Spring Boot 3) or PHP (Laravel or plain PHP);
- front end: `@osos/dashboard` npm package only for Angular 21; BundleJs `@osos/dashboard-js` for everything else (JSP, Thymeleaf, Blade, plain PHP pages, React, Vue, older Angular);
- the files you plan to add and the files you plan to change.

Write the report in the chat and save it as `osos-dashboard-ai/host-inspection.md`: the table with findings and file references, the decisions, the file plan, and one list of questions for what you could not find. Typical questions:
1. OSOS Dashboard service URL (the sample host for development, their own host for production) and the names of the environment variables for the client id and secret.
2. Which product roles get which Dashboard capabilities: `Viewer`, `Builder`, `DatasetAdmin`, `ConnectionAdmin`, `TenantAdmin`. They do not include each other; readers always need `Viewer`.
3. Tenant id per user, or none for a single-tenant product.
4. Module codes.
5. Which pages they want. Default: Insight Hub, Dashboard, Dataset, Filtering, Hierarchy, Data Sources, Dashboard Access.
6. Which calls need a product rule (Way 2) or product data (Way 3), if any.

Wait for the answers. Continue only after the developer confirms the plan.

## Step 1 · Back end (once)

Java (Spring Boot 3):
1. Add the dependency `om.osos:osos-dashboard-host` in the build file found in Step 0 (Nexus `maven-releases`).
2. In the product's configuration file: `osos.dashboard.base-url`, `client-id: ${...}`, `client-secret: ${...}`, `route-prefix: /osos-dashboard/api/v1/embed`, `proxy-enabled: true`. Use the product's secret mechanism.
3. One component implementing `OsosDashboardUserProvider` that uses the current-user code from Step 0 and returns `new DashboardUser(id, email, fullName, roles, capabilities, tenantId, attributes)`; `null` when nobody is signed in.
4. Protect `/osos-dashboard/**` the same way the product protects its own pages. If the product uses CSRF, make the bridge or interceptor send the product's CSRF token. Exclude the proxy route from any request-body logging.

PHP:
1. Add `osos/dashboard-host` with Composer (from the package the OSOS team gives).
2. Settings: `OSOS_DASHBOARD_URL`, `OSOS_DASHBOARD_CLIENT_ID`, `OSOS_DASHBOARD_CLIENT_SECRET` (Windows PHP also `OSOS_DASHBOARD_CA_BUNDLE`), through the product's own config.
3. Laravel: register `OsosDashboardServiceProvider` and implement `DashboardUserResolver` with the current-user code from Step 0. Plain PHP: route `/osos-dashboard/api/v1/embed/*` to `PlainPhpProxy::run($connection->proxy(), fn () => currentUser())`.
4. Same protection, CSRF and logging rules as Java.

Check: signed in, `GET /osos-dashboard/api/v1/embed/me/capabilities` returns the user id, roles and capabilities.

## Step 2 · Front end (once)

BundleJs:
1. Put the `@osos/dashboard-js` files (`main.js`, `chunk-*.js`, `styles.css`, `media/`, `assets/`) in the static folder found in Step 0, for example `/osos-dashboard/`, and make sure the build copies them.
2. On Dashboard pages only: load `styles.css`, then the bridge script, then `main.js` (`type="module"`).
3. The bridge (copy it from `references/implementation.md`) listens to `osos-request` and sends each call to the back end: Way 1 to `/osos-dashboard/api/v1/embed` + `path`; Way 2 and 3 only for calls in its route table. Reply with the parsed JSON (`null` for an empty body); for `/download` reply with the raw `Response`; on errors call `fail({ status, error })`. Add the product's CSRF header if Step 0 found one.
4. `await customElements.whenDefined('<tag>')` before creating an `osos-*` element or listening to its events. Set the builder mode as the property `builder.dashboardMode = 2`, never as an attribute.

npm (Angular 21):
1. `npm install @osos/dashboard` with its peer packages.
2. `provideOsosDashboardEmbed({ baseUrl: '/osos-dashboard', getToken: () => of(''), getModule: () => '<MODULE>' })` and `provideHttpClient(withInterceptors([dashboardEmbedAuthInterceptor]))`. Add an interceptor only for calls taken over in Way 2 or 3.

Language and look, from Step 0 rows 12 and 13:
- Translations: add the Dashboard keys (from `osos-dashboard-en-US.json`, delivered with the packages) to the product's translation files for each product language; pass them through ngx-translate (npm) or `window.OsosDashboardElementsOptions = { language, translations }` before `main.js` (BundleJs). Use the product's current language; `dir="rtl"` for right-to-left languages.
- Colours and fonts: map the product's theme tokens to the `--osos-*` CSS variables (see `references/overview.md`).
- Offline: the packages carry their own fonts and icons; add no CDN links.

## Step 3 · Pages

The packages have no list pages. Build each list with the product's own components from Step 0 row 11, add the pages to the product's menu and router from row 10, and show each page only when the user's capabilities allow it. Menu names that match the OSOS ERP: Insight Hub, Dashboard, Dataset, Hierarchy, Filtering, Data Sources, Dashboard Access. Page table: `references/implementation.md`, Step 5.

- Insight Hub: `GET /dashboard/hub?moduleCode=<MODULE>` with header `X-Dashboard-Module`; a click opens `<osos-dashboard-viewer dashboard-id>`.
- Dashboard: list from `GET /dashboard/all`; New opens `<osos-create-dashboard>` (event `created` opens the builder); Edit opens the builder; Delete `DELETE /dashboard/{id}`. Publish: in the builder, Save ▾ then Save and publish.
- Dataset, Filtering, Hierarchy: list plus `<osos-dataset-form>`, `<osos-filter-form>`, `<osos-hierarchy-form>` (`*-id`, `mode` create, update or view).
- Data Sources: `<osos-data-sources>`; the product's Add button calls `element.openDialog()`; answer `connectorRequest` with the route map in `references/overview.md`; `listPrincipals` returns the product's roles and users.
- Dashboard Access: `<osos-access>` with `principals` from the product's roles and users (ids equal to what the user provider sends); answer `principalSelected`, `save` and the option requests.

## Step 4 · Way 2 and Way 3 (only where the developer asked)

- Way 2 (product rule around an OSOS call): a product endpoint, written in the product's controller style, calls the library method from `references/api-reference.md` (Java `OsosDashboardClient`, PHP `$connection->client($user)`); route that one call to it in the bridge or interceptor.
- Way 3 (product data, no OSOS call): the product endpoint returns exactly the JSON in `references/json-formats.md` for that call. A whole dashboard from product data needs five answers: chart templates, the dashboard, its filters, the export list and one widget-data answer per widget.

## Step 5 · Security check

- Secret only in environment variables or the product's secret store; nothing secret in code, logs, commits or the browser.
- No request-body logging on the proxy route.
- Real roles and only the needed capabilities in the user provider; `TenantAdmin` for admins only.
- Proxy route and every Dashboard page behind the product login, with the product's CSRF rule.
- Data connections use read-only database users.

## Step 6 · Verify and report

1. Build and start the product the way Step 0 row 17 found.
2. As an admin: open each page, create a dashboard, add a widget, Save and publish.
3. Grant it to a role on Dashboard Access. Sign in as a user with that role and as one without it: the first sees it in the Insight Hub, the second does not.
4. Switch the product language and theme: the Dashboard screens follow.
5. Tell the developer clearly: AI can make mistakes, so review every change, build and test it before committing.
6. Report: files added and changed (one line each), how roles, capabilities and tenant are mapped, which calls use Way 2 or 3, what you ran and verified, and what the developer still has to provide (credentials in the secret store, a read-only database user, the production service host).
