import { readFileSync, writeFileSync, readdirSync } from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { marked } = require('C:/OSOS/Web/ososerp-web/node_modules/marked/lib/marked.cjs');

const root = 'C:/OSOS/POC/EmberdPOC/guide-html';
const jsonDir = 'C:/Users/Dell/AppData/Local/Temp/claude/97f7e6caacc27358/a14992e9-94d2-497e-be52-da792582e29c/scratchpad/json-formats';
const apiFile = 'C:/Users/Dell/AppData/Local/Temp/claude/97f7e6caacc27358/a14992e9-94d2-497e-be52-da792582e29c/scratchpad/api-reference.md';

marked.setOptions({ gfm: true, headerIds: false, mangle: false });

const read = file => readFileSync(file, 'utf8');

const arrow = id => `<defs><marker id="${id}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" class="d-arrow"/></marker></defs>`;
const box = (x, y, w, h, cls = '') => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="10" class="d-box ${cls}"/>`;
const text = (x, y, s, cls = 'd-text') => `<text x="${x}" y="${y}" class="${cls}">${s}</text>`;

const diagrams = {
  ways: `<figure class="diagram"><svg viewBox="0 0 760 292" role="img" aria-label="One OSOS screen, three ways to answer its calls">${arrow('a1')}
${text(24, 34, 'One OSOS screen, three ways to answer its calls', 'd-title')}
<g class="d-line" marker-end="url(#a1)"><path d="M164 92H200"/><path d="M164 164H200"/><path d="M164 236H200"/><path d="M430 92H466"/><path d="M430 164H466"/><path d="M430 236H466"/></g>
${box(24, 64, 140, 200)}${text(36, 140, 'OSOS screen', 'd-name')}${text(36, 158, 'npm or BundleJs', 'd-sub')}${text(36, 174, 'sends every call', 'd-sub')}${text(36, 190, 'to your back end', 'd-sub')}
${box(200, 64, 230, 56, 'w1')}${text(212, 88, 'Way 1 · Proxy route', 'd-name')}${text(212, 105, '/osos-dashboard/api/v1/embed/**', 'd-sub')}
${box(466, 64, 270, 56, 'w1')}${text(478, 88, 'OSOS Dashboard service', 'd-name')}${text(478, 105, 'answers everything, no code per call', 'd-sub')}
${box(200, 136, 230, 56, 'w2')}${text(212, 160, 'Way 2 · Your endpoint', 'd-name')}${text(212, 177, '/my-api/... with your own rule', 'd-sub')}
${box(466, 136, 270, 56, 'w2')}${text(478, 160, 'OSOS service via client.method()', 'd-name')}${text(478, 177, 'your rule before and after the call', 'd-sub')}
${box(200, 208, 230, 56, 'w3')}${text(212, 232, 'Way 3 · Your own data', 'd-name')}${text(212, 249, '/my-api/own/... endpoints', 'd-sub')}
${box(466, 208, 270, 56, 'w3')}${text(478, 232, 'Your database or logic', 'd-name')}${text(478, 249, 'answer in the OSOS JSON shape', 'd-sub')}
</svg><figcaption>Mix the three ways per call. Start with Way 1.</figcaption></figure>`,

  how: `<figure class="diagram"><svg viewBox="0 0 760 360" role="img" aria-label="The browser talks only to the product back end">${arrow('a2')}
${text(24, 34, 'The browser talks only to the product back end', 'd-title')}
<g class="d-line" marker-end="url(#a2)"><path d="M174 164H206"/><path d="M450 148H498"/><path d="M450 220H482V180H498"/><path d="M617 192V248"/><path d="M450 292H498"/></g>
${box(24, 120, 150, 88)}${text(36, 144, 'Browser', 'd-name')}${text(36, 160, 'Product page', 'd-sub')}${text(36, 176, 'OSOS elements', 'd-sub')}${text(36, 192, 'osos-request events', 'd-sub')}
${box(206, 64, 260, 272, 'accent')}${text(222, 88, 'Product back end (Java / PHP)', 'd-name')}${text(222, 104, 'osos-dashboard-host library', 'd-sub')}
${box(222, 120, 228, 56, 'w1')}${text(234, 144, 'Proxy route', 'd-name')}${text(234, 160, 'Option B', 'd-sub')}
${box(222, 192, 228, 56, 'w2')}${text(234, 216, 'Own endpoints + logic', 'd-name')}${text(234, 232, 'Option A', 'd-sub')}
${box(222, 264, 228, 56, 'w3')}${text(234, 288, 'Own data endpoints', 'd-name')}${text(234, 304, 'no OSOS service call', 'd-sub')}
${box(498, 120, 238, 72)}${text(510, 144, 'OSOS Dashboard service', 'd-name')}${text(510, 160, 'sample host or your own host', 'd-sub')}${text(510, 176, 'dashboards, datasets, grants', 'd-sub')}
${box(498, 248, 238, 56)}${text(510, 272, 'Product database', 'd-name')}${text(510, 288, 'read directly or as a connection', 'd-sub')}
${text(627, 224, 'read-only queries', 'd-sub')}
</svg><figcaption>Secrets and tokens stay in the product back end.</figcaption></figure>`,

  flow: `<figure class="diagram"><svg viewBox="0 0 760 150" role="img" aria-label="Five steps take a database to a published dashboard">${arrow('a3')}
${text(24, 34, 'Five steps take a database to a published dashboard', 'd-title')}
<g class="d-line" marker-end="url(#a3)"><path d="M156 96H171"/><path d="M303 96H318"/><path d="M450 96H465"/><path d="M597 96H612"/></g>
${[['1 Connect', 'your database', 'osos-data-sources', ''], ['2 Dataset', 'SQL or designer', 'osos-dataset-form', ''], ['3 Dashboard', 'widgets, layout', 'builder', ''], ['4 Publish', 'Save and publish', 'grant to roles', ''], ['5 Insight Hub', 'users open it', 'viewer, export', 'w1']]
    .map(([n, a, b, c], i) => { const x = 24 + i * 147; return box(x, 60, 132, 72, c) + text(x + 12, 84, n, 'd-name') + text(x + 12, 100, a, 'd-sub') + text(x + 12, 116, b, 'd-sub'); }).join('')}
</svg></figure>`,
};

const md = source => marked.parse(source).replace(/<p>\{\{diagram:(\w+)\}\}<\/p>/g, (_m, name) => diagrams[name]);

const viewerFix = s => s.replace(/"xyPayload": \{"\.\.\.":"chart payload per dataShape"\}/g,
  '"xyPayload": {"labels":["Muscat","Sohar","Salalah","Nizwa"],"values":[91000,58000,56000,37000],"kpi":242000}');

const jsonIntro = `When your own endpoint answers a screen's call (Way 3), or changes an OSOS answer (Way 2), it must return exactly the JSON below. Each page lists every call its screen makes, with the request it sends and the answer it expects. Enums are numbers, ids are GUID strings, field names are camelCase. In Way 1 you never write any of this: the proxy passes the OSOS answers through.

For a pie, donut or funnel widget (\`dataShape\` 1) the widget data answer carries \`"slicePayload": {"data": [{"name": "Laptops", "value": 102000}]}\` instead of \`xyPayload\`.\n\n`;
const jsonMd = jsonIntro + readdirSync(jsonDir).filter(f => f.endsWith('.md')).sort()
  .map(f => viewerFix(read(`${jsonDir}/${f}`))).join('\n\n');

const apiMd = read(apiFile).replace(/^# .*\n+/, '');

const tabs = [
  { id: 'overview', label: 'Overview', html: diagrams.ways + md(read(`${root}/src/overview.md`)) },
  { id: 'implementation', label: 'Implementation guide', html: md(read(`${root}/src/implementation.md`)) },
  { id: 'json', label: 'JSON formats', html: md(jsonMd) },
  { id: 'api', label: 'API reference', html: md(apiMd) },
  { id: 'ai-kit', label: 'AI assistant kit', html: md(read(`${root}/src/ai-kit.md`)) },
];

const decorate = html => html
  .replace(/<table>/g, '<div class="table-wrap"><table>').replace(/<\/table>/g, '</table></div>')
  .replace(/<pre><code class="language-(\w+)">/g, '<pre data-lang="$1"><button class="copy" type="button">Copy</button><code>')
  .replace(/<pre><code>/g, '<pre><button class="copy" type="button">Copy</button><code>')
  .replace(/<th>(Way 1[^<]*|Option B[^<]*)<\/th>/g, '<th class="w1">$1</th>')
  .replace(/<th>(Way 2[^<]*|Option A[^<]*)<\/th>/g, '<th class="w2">$1</th>')
  .replace(/<th>(Way 3[^<]*|Own data[^<]*)<\/th>/g, '<th class="w3">$1</th>');

let slug = 0;
const withIds = html => html.replace(/<h2>(.*?)<\/h2>/g, (_m, inner) => `<h2 id="s${++slug}">${inner}</h2>`);

const sections = tabs.map(tab => {
  const body = withIds(decorate(tab.html));
  const toc = [...body.matchAll(/<h2 id="(s\d+)">(.*?)<\/h2>/g)]
    .map(([, id, inner]) => `<li><a href="#${tab.id}" data-target="${id}">${inner.replace(/<[^>]+>/g, '')}</a></li>`).join('');
  return `<section class="tab" id="tab-${tab.id}" data-tab="${tab.id}" hidden><nav class="toc" aria-label="On this page"><p class="toc-label">On this page</p><ul>${toc}</ul></nav><article class="prose">${body}</article></section>`;
}).join('\n');

const template = read(`${root}/src/template.html`);
const out = template
  .replace('{{tabs}}', tabs.map(t => `<a class="tab-link" href="#${t.id}" data-tab="${t.id}">${t.label}</a>`).join(''))
  .replace('{{sections}}', sections);
writeFileSync(`${root}/osos-dashboard-integration-guide.html`, out);
console.log('bytes', Buffer.byteLength(out), 'tabs', tabs.length);
