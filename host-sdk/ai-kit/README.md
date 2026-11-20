# OSOS Dashboard AI kit

> **AI can make mistakes. Review all generated code before you commit.**

Instructions that let any AI coding assistant add the OSOS Dashboard to a Java or PHP product. The assistant always inspects your project first, writes what it found, and waits for your confirmation before it changes anything.

## What is inside

| Path | What it is |
| --- | --- |
| `osos-dashboard-ai/INSTRUCTIONS.md` | the instructions, the same for every tool: Step 0 inspect the host project, then back end, front end, pages, own endpoints or own data, security check, verification |
| `osos-dashboard-ai/references/` | overview, implementation guide, API reference (107 endpoints with Java and PHP methods), JSON formats per page, full endpoint catalog |
| `.claude/skills/`, `.claude/agents/` | Claude Code skill and agent |
| `.agent/rules/`, `.agent/workflows/` | Google Antigravity rule and workflow |
| `.cursor/rules/` | Cursor rule |
| `.github/prompts/` | GitHub Copilot prompt file (VS Code, JetBrains) |
| `.windsurf/workflows/` | Windsurf workflow |
| `AGENTS.snippet.md` | a section to add to `AGENTS.md` (Codex, Cursor, Jules and others) or `GEMINI.md` (Gemini CLI) |

Every tool file only points to `osos-dashboard-ai/INSTRUCTIONS.md`, so all tools follow the same steps.

## Install

Copy the folder `osos-dashboard-ai` and the folder of your tool into the root of your product repository. Merge with folders that already exist; do not overwrite your own files.

```bash
cp -r ai-kit/osos-dashboard-ai /path/to/your-product/
cp -r ai-kit/.agent /path/to/your-product/        # Antigravity
cp -r ai-kit/.cursor /path/to/your-product/       # Cursor
cp -r ai-kit/.claude /path/to/your-product/       # Claude Code
cp -r ai-kit/.github /path/to/your-product/       # GitHub Copilot
cp -r ai-kit/.windsurf /path/to/your-product/     # Windsurf
```

For Codex, Gemini CLI or other tools that read `AGENTS.md` or `GEMINI.md`, add the text of `AGENTS.snippet.md` to that file.

For a chat assistant without repository rules, attach `osos-dashboard-ai/INSTRUCTIONS.md` and your project files, and ask it to follow the instructions.

## Use

| Tool | How to start |
| --- | --- |
| Antigravity | run the workflow `/osos-dashboard-integration`, or ask "Add the OSOS Dashboard to this project" |
| Cursor | ask in Agent mode "Add the OSOS Dashboard to this project" (the rule loads by its description), or mention `@osos-dashboard-integration` |
| Claude Code | ask "Add the OSOS Dashboard to this project", run `/osos-dashboard-integration`, or use the `osos-dashboard-integrator` agent |
| GitHub Copilot | in Agent mode run `/osos-dashboard-integration` |
| Windsurf | run the workflow `/osos-dashboard-integration` |
| Codex, Gemini CLI | ask "Add the OSOS Dashboard to this project" |

## What happens

1. The assistant inspects your project: build, versions, login and current user, roles, tenant, modules, secrets, CSRF, logging, menu and router, list and dialog components, translations, colours, static files, Content-Security-Policy, offline needs.
2. It writes the findings, the file plan and its questions to `osos-dashboard-ai/host-inspection.md` and waits for your answers.
3. After you confirm, it adds the back-end library and user provider, the front end, and the Dashboard pages with your own components, language and colours.
4. It runs the product, checks publish and role access, and reports what changed.

Have ready: the OSOS Dashboard service URL, the names of the environment variables that hold your client id and secret (never paste the secret into the chat), your role-to-capability mapping, and your tenant rule.

Keep the OSOS host samples (`host-samples/`) in the workspace if you can; the assistant uses them as working examples.
