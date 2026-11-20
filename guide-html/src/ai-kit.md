<div class="ai-warning" role="note"><span aria-hidden="true">&#9888;</span><div><strong>AI can make mistakes.</strong><p>Review all generated code before you commit: read every change, build and test it, and check the security points yourself.</p></div></div>

The OSOS Dashboard AI kit lets your AI coding assistant do the integration in your own product: Antigravity, Cursor, Claude Code, GitHub Copilot, Windsurf, Codex, Gemini CLI or any chat assistant. Every tool follows the same instructions, and every run starts by inspecting your project. The assistant changes nothing until you confirm what it found.

## What you get

The file `osos-dashboard-ai-kit.zip` is delivered with the libraries and packages.

| Path | What it is |
| --- | --- |
| `osos-dashboard-ai/INSTRUCTIONS.md` | the instructions every tool follows: inspect the host project, back end, front end, pages, own endpoints or own data, security check, verification |
| `osos-dashboard-ai/references/` | the same content as this guide: overview, implementation guide, API reference (107 endpoints), JSON formats per page, full endpoint catalog |
| `.agent/` | Antigravity rule and workflow |
| `.cursor/rules/` | Cursor rule |
| `.claude/` | Claude Code skill and agent |
| `.github/prompts/` | GitHub Copilot prompt file (VS Code, JetBrains) |
| `.windsurf/workflows/` | Windsurf workflow |
| `AGENTS.snippet.md` | a section for `AGENTS.md` (Codex and others) or `GEMINI.md` (Gemini CLI) |

The tool files only point to `osos-dashboard-ai/INSTRUCTIONS.md`, so every tool gives the same result.

## Install in three steps

1. Unzip the kit.
2. Copy the folder `osos-dashboard-ai` into the root of your product repository.
3. Copy the folder of your tool into the same root, and merge it with a folder that already exists. Do not overwrite your own rules.

```bash
cp -r osos-dashboard-ai /path/to/your-product/
cp -r .agent    /path/to/your-product/   # Antigravity
cp -r .cursor   /path/to/your-product/   # Cursor
cp -r .claude   /path/to/your-product/   # Claude Code
cp -r .github   /path/to/your-product/   # GitHub Copilot
cp -r .windsurf /path/to/your-product/   # Windsurf
```

For Codex, Gemini CLI or another tool that reads `AGENTS.md` or `GEMINI.md`, add the text of `AGENTS.snippet.md` to that file. For a chat assistant without repository rules, attach `osos-dashboard-ai/INSTRUCTIONS.md` with your project files and ask it to follow the instructions.

## Start it

| Tool | How to start |
| --- | --- |
| Antigravity | run the workflow `/osos-dashboard-integration`, or ask: Add the OSOS Dashboard to this project |
| Cursor | in Agent mode ask: Add the OSOS Dashboard to this project; or mention `@osos-dashboard-integration` |
| Claude Code | ask: Add the OSOS Dashboard to this project; or run `/osos-dashboard-integration`; or use the agent `osos-dashboard-integrator` |
| GitHub Copilot | in Agent mode run `/osos-dashboard-integration` |
| Windsurf | run the workflow `/osos-dashboard-integration` |
| Codex, Gemini CLI | ask: Add the OSOS Dashboard to this project |

You can name what you want in the same message, for example: *Add the OSOS Dashboard with the Insight Hub for the Sales module and the dashboard builder for managers.*

## What the assistant does

### 1. Inspects your project first

It reads your repository and records, with the file and line where it found each one:

- build and versions (Spring Boot, Java, PHP, Laravel, front-end framework);
- back-end layout, controller style and configuration files;
- login, and the exact code that returns the current user;
- user id, email and name, roles and permissions, tenant or company, modules;
- how secrets are read;
- CSRF, CORS, context path, filters that log request bodies;
- menu, router, and the table, button, dialog and message components of your list pages;
- translation files, right-to-left support, colours, fonts, dark mode;
- where static files are served from, Content-Security-Policy, offline needs;
- any OSOS Dashboard code already in the project; how tests run and how the app starts.

### 2. Writes a report and waits for you

It saves the findings, the files it plans to add or change, and its questions in `osos-dashboard-ai/host-inspection.md`. Review it and answer the questions. Nothing in your product changes before you confirm.

### 3. Builds the integration your way

- **Back end:** the `osos-dashboard-host` library, the settings, and the user provider built on your current-user code, roles and tenant. The proxy route sits behind your login and your CSRF rule, and is left out of request-body logging.
- **Front end:** BundleJs for any page, or the npm package for Angular 21, with the bridge or interceptor.
- **Pages:** Insight Hub, Dashboard, Dataset, Filtering, Hierarchy, Data Sources and Dashboard Access, built with your own components, added to your menu and router, and shown by capability.
- **Language and look:** the Dashboard texts in your translation files and your colours mapped to the OSOS theme variables. No CDN links, so it works offline.
- **Way 2 or Way 3** only for the calls you name.

### 4. Checks and reports

It runs the security check, starts your product, creates and publishes a dashboard, grants it to a role, and confirms that a user with that role sees it in the Insight Hub and a user without it does not. Then it reports the files it changed, the role and tenant mapping, and anything you still have to provide.

## Have these ready

| Item | Example |
| --- | --- |
| OSOS Dashboard service URL | the sample host for development, your own host for production |
| Names of the environment variables for the client id and secret | `OSOS_DASHBOARD_CLIENT_ID`, `OSOS_DASHBOARD_CLIENT_SECRET` |
| Role to capability mapping | Sales Manager: Viewer, Builder. IT Admin: Viewer, DatasetAdmin, ConnectionAdmin, TenantAdmin |
| Tenant rule | the company id of the signed-in user, or none |
| Module codes | SALES, HR |
| A read-only database user | for data connections |

Never paste the secret into the assistant. Give only the name of the environment variable that holds it; the instructions forbid the assistant to ask for, print, log or write a secret.

## Tips

- Keep the OSOS host samples (`host-samples/`) in the workspace: the assistant uses the Java and PHP sample products as working examples.
- Work in a new branch. AI can make mistakes: review every change before you commit, and review the pull request like any other.
- To add a page later, ask for that page only; the assistant reads `host-inspection.md` again and follows the same rules.
