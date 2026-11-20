import { call, proxy } from '../api.js';
import { text } from '../host-text.js';
import { can, state } from '../state.js';
import { button, el, notify, onlyInWays12, pageHead, setPage } from '../ui.js';

const enc = encodeURIComponent;

// <osos-data-sources> asks the host for every call with 'connectorRequest' { method, args }. The host maps each to a route.
const CONNECTOR_CALLS = {
  getTypes: () => proxy('GET', '/data-sources/types'),
  getAll: () => proxy('GET', '/data-sources'),
  getById: id => proxy('GET', `/data-sources/${id}`),
  create: request => proxy('POST', '/data-sources', request),
  update: (id, request) => proxy('PUT', `/data-sources/${id}`, request),
  delete: id => proxy('DELETE', `/data-sources/${id}`),
  test: request => proxy('POST', '/data-sources/test', request),
  testSaved: id => proxy('POST', `/data-sources/${id}/test`),
  getObjects: id => proxy('GET', `/data-sources/${id}/objects`),
  getColumns: (id, object) => proxy('GET', `/data-sources/${id}/columns?schema=${enc(object.schema ?? '')}&name=${enc(object.name)}`),
  getRelationships: id => proxy('GET', `/data-sources/${id}/relationships`),
  previewObject: (id, object) => proxy('POST', `/data-sources/${id}/preview`, object),
  getPermissions: id => proxy('GET', `/data-sources/${id}/permissions`),
  savePermissions: (id, permissions) => proxy('PUT', `/data-sources/${id}/permissions`, permissions),
  renderDesign: (id, design) => proxy('POST', `/data-source-queries/${id}/design/render`, { design }),
  validateFormula: (id, request) => proxy('POST', `/data-source-queries/${id}/design/validate-formula`, request),
  previewQuery: (id, request) => proxy('POST', `/data-source-queries/${id}/preview`, request),
  describeQuery: (id, request) => proxy('POST', `/data-source-queries/${id}/describe`, request),
  listPrincipals: () => call('GET', '/my-api/roles-and-users'),
};

export function showConnections() {
  if (state.way === '3') return onlyInWays12();

  const sources = el('osos-data-sources');
  sources.features = { isEnabled: true, isMySqlEnabled: true };
  const add = can('ConnectionAdmin')
    ? button(text('addDataSource'), () => sources.openDialog())
    : el('span', { className: 'muted' }, 'Adding a data source needs ConnectionAdmin.');

  setPage(
    pageHead(text('connections'), add),
    el('p', { className: 'muted' }, 'Connect your own database (PostgreSQL, SQL Server, MySQL). The OSOS Dashboard service must be able to reach it. Passwords never appear in the call log.'),
    sources,
  );

  const load = async () => {
    sources.isLoading = true;
    try {
      sources.dataSources = await CONNECTOR_CALLS.getAll();
    } catch (error) {
      notify(error.message, 'error');
    } finally {
      sources.isLoading = false;
    }
  };

  sources.addEventListener('connectorRequest', event => {
    const { method, args } = event.detail.args;
    event.detail.reply(CONNECTOR_CALLS[method](...args));
  });
  sources.addEventListener('saved', () => { notify('Data source saved.', 'ok'); load(); });
  sources.addEventListener('testConnection', async event => {
    sources.testingId = event.detail;
    try {
      const result = await CONNECTOR_CALLS.testSaved(event.detail);
      notify(result?.success === false ? `Test failed: ${result.message ?? ''}` : 'Connection OK.', result?.success === false ? 'error' : 'ok');
    } catch (error) {
      notify(`Test failed: ${error.message}`, 'error');
    } finally {
      sources.testingId = null;
      load();
    }
  });
  // The element has already asked "Delete?" in its own dialog; the host only makes the call.
  sources.addEventListener('deleteDataSource', async event => {
    const source = event.detail;
    try {
      await CONNECTOR_CALLS.delete(source.id);
      notify(`${text('deleted')} "${source.name}".`, 'ok');
      load();
    } catch (error) {
      notify(error.message, 'error');
    }
  });
  load();
}
