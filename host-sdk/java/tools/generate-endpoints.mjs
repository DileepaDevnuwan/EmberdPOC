import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const javaRoot = join(here, '..');
const catalog = JSON.parse(readFileSync(join(javaRoot, '..', 'catalog', 'endpoints.json'), 'utf8'));
const pkgDir = join(javaRoot, 'src', 'main', 'java', 'om', 'osos', 'dashboard', 'host');
const testDir = join(javaRoot, 'src', 'test', 'java', 'om', 'osos', 'dashboard', 'host');

const ODATA = new Set(['$top', '$skip', '$orderby', '$filter', '$jsonFilter', '$count']);
const DROPDOWN = new Set(['valueField', 'labelField', 'search', 'skip', 'take', 'values']);
const WRAPPED = { addWidget: 'widget', updateWidget: 'widget', createMetric: 'metric', updateMetric: 'metric' };

function javaType(type) {
  if (type === 'bool') return 'boolean';
  if (type === 'int') return 'int';
  if (type.endsWith('[]')) return 'List<String>';
  return 'String';
}

function describe(e) {
  const route = (e.routeParams || []).map(r => ({ name: r.name, type: 'String' }));
  const query = e.query || [];
  const required = query.filter(q => q.required).map(q => ({ query: q.name, name: q.type.endsWith('[]') ? q.name + 's' : q.name, type: javaType(q.type), array: q.type.endsWith('[]') }));
  const optional = query.filter(q => !q.required && !ODATA.has(q.name));
  const hasPage = query.some(q => ODATA.has(q.name));
  const dropdown = optional.length > 2 && optional.every(q => DROPDOWN.has(q.name));
  const named = dropdown ? [] : optional.map(q => ({ name: q.name, type: 'String' }));
  const params = [...route, ...required, ...named];
  if (dropdown) params.push({ name: 'options', type: 'DropdownQuery' });
  if (hasPage) params.push({ name: 'page', type: 'PageQuery' });
  if (e.body) params.push({ name: 'body', type: 'Object' });
  return { route, required, named, dropdown, hasPage, params };
}

function pathExpr(path) {
  const parts = path.replace(/^\//, '').split(/(\{[^}]+\})/).filter(Boolean);
  return parts.map(p => (p.startsWith('{') ? `segment(${p.slice(1, -1)})` : JSON.stringify(p))).join(' + ');
}

function queryExpr(d) {
  const steps = [];
  if (d.hasPage) steps.push('.page(page)');
  for (const r of d.required) steps.push(r.array ? `.addAll("${r.query}", ${r.name})` : `.add("${r.query}", ${r.name})`);
  for (const n of d.named) steps.push(`.add("${n.name}", ${n.name})`);
  if (d.dropdown) steps.push('.dropdown(options)');
  return steps.length ? `QueryString.create()${steps.join('')}` : 'QueryString.create()';
}

function bodyExpr(e) {
  if (!e.body) return 'null';
  const key = WRAPPED[e.name];
  return key ? `wrap("${key}", body)` : 'body';
}

const methods = [];
for (const e of catalog) {
  if (e.name === 'requestToken') continue;
  const d = describe(e);
  const sig = d.params.map(p => `${p.type} ${p.name}`).join(', ');
  const args = d.params.map(p => p.name).join(', ');
  const ret = e.isFileDownload ? 'DashboardFile' : 'JsonNode';
  let invoke = e.isFileDownload
    ? `download(${pathExpr(e.path)}, moduleHeader)`
    : `call("${e.method}", ${pathExpr(e.path)}, ${queryExpr(d)}, ${bodyExpr(e)}, moduleHeader)`;
  if (('        return ' + invoke + ';').length > 120 && !e.isFileDownload) {
    invoke = `call("${e.method}", ${pathExpr(e.path)},\n                ${queryExpr(d)}, ${bodyExpr(e)}, moduleHeader)`;
  }
  const header = (params) => {
    const line = `    public ${ret} ${e.name}(${params}) {`;
    if (line.length <= 120) return line;
    const indent = ' '.repeat(`    public ${ret} ${e.name}(`.length);
    const list = params.split(', ');
    const cut = Math.ceil(list.length / 2);
    return `    public ${ret} ${e.name}(${list.slice(0, cut).join(', ')},\n${indent}${list.slice(cut).join(', ')}) {`;
  };
  if (e.needsModuleHeader) {
    const fallback = e.name === 'getInsightHub' ? 'moduleOr(moduleCode)' : 'defaultModule()';
    methods.push(`${header(sig)}\n        return ${e.name}(${args}${args ? ', ' : ''}${fallback});\n    }\n`);
    methods.push(`${header(sig + (sig ? ', ' : '') + 'String moduleHeader')}\n        return ${invoke};\n    }\n`);
  } else {
    methods.push(`${header(sig)}\n        String moduleHeader = null;\n        return ${invoke};\n    }\n`);
  }
}

const endpoints = `package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

public abstract class DashboardEndpoints {

    protected abstract JsonNode call(String method, String path, QueryString query, Object body, String moduleHeader);

    protected abstract DashboardFile download(String path, String moduleHeader);

    protected abstract String defaultModule();

    protected abstract Object wrap(String key, Object body);

    protected String moduleOr(String fallback) {
        String module = defaultModule();
        return module == null || module.isBlank() ? fallback : module;
    }

    protected static String segment(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Route parameter is required");
        }
        return PageQuery.encode(value);
    }

${methods.join('\n')}}
`;
writeFileSync(join(pkgDir, 'DashboardEndpoints.java'), endpoints.replace(/\n\n}\n$/, '\n}\n'));

const sample = { boolean: 'true', int: null, String: null, 'List<String>': 'List.of("x1", "x2")' };
const cases = [];
for (const e of catalog) {
  if (e.name === 'requestToken') continue;
  const d = describe(e);
  const values = d.params.map(p => {
    if (d.route.includes(p)) return `"p-${p.name}"`;
    if (p.type === 'boolean') return 'true';
    if (p.type === 'int') return p.name === 'a' ? '1' : '2';
    if (p.type === 'List<String>') return sample['List<String>'];
    if (p.name === 'body') return 'BODY';
    if (d.required.includes(p)) return `"q-${p.name}"`;
    return 'null';
  });
  if (e.needsModuleHeader) values.push('"MODX"');
  const expectedPath = '/api/v1/embed/' + e.path.replace(/^\//, '').replace(/\{([^}]+)\}/g, 'p-$1');
  cases.push(`                route("${e.name}", "${e.method}", "${expectedPath}", ${e.needsModuleHeader}, ${!!e.body}, c -> c.${e.name}(${values.join(', ')}))`);
}

const test = `package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EndpointRoutingTest {

    private static final Map<String, Object> BODY = Map.of("k", 1);
    private static MockDashboardServer server;
    private static OsosDashboardClient client;

    @BeforeAll
    static void start() throws Exception {
        server = new MockDashboardServer();
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(server.baseUrl());
        properties.setClientId("c");
        properties.setClientSecret("s");
        ObjectMapper mapper = new ObjectMapper();
        client = new OsosDashboardClient(new DashboardGateway(properties, mapper, HttpClient.newHttpClient()),
                request -> null, mapper).forUser(new DashboardUser("u1", null, null, List.of(), List.of("TenantAdmin"), "t1"));
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    @BeforeEach
    void reset() {
        server.reset();
    }

    static Stream<Arguments> endpoints() {
        return Stream.of(
${cases.join(',\n')});
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    void callsTheCatalogRoute(String name, String method, String path, boolean moduleHeader, boolean hasBody,
                              Consumer<OsosDashboardClient> call) {
        call.accept(client);

        assertThat(server.apiRequests).hasSize(1);
        MockDashboardServer.Recorded request = server.apiRequests.get(0);
        assertThat(request.method()).isEqualTo(method);
        assertThat(request.pathAndQuery().split("\\\\?")[0]).isEqualTo(path);
        assertThat(request.header("X-Dashboard-Module")).isEqualTo(moduleHeader ? "MODX" : null);
        assertThat(request.body().length > 0).isEqualTo(hasBody);
    }

    private static Arguments route(String name, String method, String path, boolean moduleHeader, boolean hasBody,
                                   Consumer<OsosDashboardClient> call) {
        return Arguments.of(name, method, path, moduleHeader, hasBody, call);
    }
}
`;
writeFileSync(join(testDir, 'EndpointRoutingTest.java'), test);

const rows = catalog.map(e => {
  const d = describe(e);
  const params = e.name === 'requestToken' ? '' : d.params.map(p => `${p.type} ${p.name}`).join(', ');
  let body = e.body ? e.body.type : '-';
  if (WRAPPED[e.name]) body += ` (sent as {"${WRAPPED[e.name]}":...})`;
  const ret = e.name === 'requestToken' ? 'DashboardToken' : e.isFileDownload ? 'DashboardFile' : 'JsonNode';
  return `| ${e.area} | \`${e.name}(${params})\` | ${e.method} | \`${e.path}\` | ${body.replace(/\|/g, '\\|')} | ${ret} | ${e.needsModuleHeader ? 'yes' : 'no'} |`;
});
const table = '| Area | Method | HTTP | Path | Body | Returns | Module overload |\n| --- | --- | --- | --- | --- | --- | --- |\n'
  + rows.join('\n') + '\n';
const readmePath = join(javaRoot, 'README.md');
const readme = readFileSync(readmePath, 'utf8');
const start = '<!-- method-reference:start -->\n';
const end = '<!-- method-reference:end -->';
if (readme.includes(start) && readme.includes(end)) {
  writeFileSync(readmePath, readme.split(start)[0] + start + table + end + readme.split(end)[1]);
}
console.log(`generated ${methods.length} method overloads for ${catalog.length} endpoints`);

const markdown = readFileSync(join(javaRoot, '..', 'catalog', 'ENDPOINTS.md'), 'utf8');
const enumSection = markdown.split('## Enums')[1].split('\n## ')[0];
const modelDir = join(pkgDir, 'model');
let enumCount = 0;
for (const line of enumSection.split('\n')) {
  const match = line.match(/^\| (\w+) \| (.+) \|$/);
  if (!match || match[1] === 'Enum') continue;
  const [, name, list] = match;
  const constants = list.split(',').map(v => v.trim().split('=')).map(([k, v]) => `    ${k}(${v})`);
  writeFileSync(join(modelDir, `${name}.java`), `package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ${name} {
${constants.join(',\n')};

    private final int code;

    ${name}(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static ${name} fromCode(int code) {
        for (${name} value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown ${name} code " + code);
    }
}
`);
  enumCount++;
}
console.log(`generated ${enumCount} enums`);
