import { call, pageQuery, proxy } from '../api.js';
import { text } from '../host-text.js';
import { state } from '../state.js';
import { el, notify, onlyInWays12, pageHead, setPage } from '../ui.js';

const enc = encodeURIComponent;

// The host's own roles and users, in the shape <osos-access> expects. Ids are what the host puts in the token.
async function loadPrincipals() {
  const { roles, users } = await call('GET', '/my-api/roles-and-users');
  return [
    ...roles.map(role => ({ id: role.id, name: role.name, type: 'Role', meta: 'Host role' })),
    ...users.map(user => ({ id: user.id, name: user.name, type: 'User', meta: user.email })),
  ];
}

function optionsPage(page, skip, items) {
  const received = page.items?.length ?? 0;
  return { items: items.map(({ id, name }) => ({ id, name })), hasMore: received > 0 && skip + received < (page.count ?? 0) };
}

// Dashboards the current user may grant: all for a TenantAdmin, otherwise only the ones he owns.
function dashboardOptions(session) {
  return async ({ skip, take }) => {
    const page = await proxy('GET', `/dashboard/all?${pageQuery({ top: take, skip })}`);
    const isAdmin = (session.capabilities ?? []).some(c => c.toLowerCase() === 'tenantadmin');
    const owned = (page.items ?? []).filter(d => isAdmin || d.ownerId?.toLowerCase() === session.userId?.toLowerCase());
    return optionsPage(page, skip, owned);
  };
}

async function datasetOptions({ skip, take }) {
  const page = await proxy('GET', `/dashboard-datasets?${pageQuery({ top: take, skip })}`);
  return optionsPage(page, skip, page.items ?? []);
}

async function datasetFields(datasetId) {
  const dataset = await proxy('GET', `/dashboard-datasets/${datasetId}`);
  return dataset.fields ?? [];
}

// Host logic before save: an optional row rule on every dataset grant (column = token attribute "region").
function withRowRule(request, column) {
  if (!column) return request;
  return {
    ...request,
    datasets: (request.datasets ?? []).map(grant => ({ ...grant, rowRuleColumn: column, rowRuleAttribute: 'region' })),
  };
}

function rowRulePanel() {
  const column = el('input', { type: 'text', placeholder: 'e.g. Region', className: 'search' });
  const panel = el('details', { className: 'host-panel' },
    el('summary', {}, 'Host row rule (optional)'),
    el('p', { className: 'muted' }, 'The Sales viewer\'s token carries attributes { region: ["North"] }. Type a dataset column here and the host adds a row rule to every dataset grant it saves, so that user sees only rows where the column is one of his "region" values. Needs the RowSecurity licence feature.'),
    el('label', {}, 'Row rule column ', column));
  return { panel, column: () => column.value.trim() };
}

export async function showAccess() {
  if (state.way === '3') return onlyInWays12();

  const access = el('osos-access');
  const rowRule = rowRulePanel();
  setPage(
    pageHead(text('access')),
    el('p', { className: 'muted' }, 'Grant dashboards and datasets to the host\'s own roles and users. A viewer needs View on the dashboard and Use on its dataset.'),
    rowRule.panel,
    access,
  );

  const session = await proxy('GET', '/me/capabilities');
  access.principals = await loadPrincipals();

  const load = async principal => {
    access.loading = true;
    try {
      access.access = await proxy('GET', `/dashboard-access/${principal.type}/${enc(principal.id)}`);
    } catch (error) {
      notify(error.message, 'error');
    } finally {
      access.loading = false;
    }
  };

  access.addEventListener('principalSelected', event => load(event.detail));
  access.addEventListener('save', async event => {
    const { principal, request } = event.detail;
    try {
      await proxy('PUT', `/dashboard-access/${principal.type}/${enc(principal.id)}`, withRowRule(request, rowRule.column()));
      notify(`Access of ${principal.type.toLowerCase()} "${principal.name}" saved.`, 'ok');
      load(principal);
    } catch (error) {
      notify(error.message, 'error');
    }
  });
  access.addEventListener('dashboardOptionsRequest', event => event.detail.reply(dashboardOptions(session)(event.detail.args)));
  access.addEventListener('datasetOptionsRequest', event => event.detail.reply(datasetOptions(event.detail.args)));
  access.addEventListener('datasetFieldsRequest', event => event.detail.reply(datasetFields(event.detail.args)));
}
