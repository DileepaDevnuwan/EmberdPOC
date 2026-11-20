import { call, log, pageQuery, proxy } from '../api.js';
import { text } from '../host-text.js';
import { state } from '../state.js';
import { el, listPage, notify, onlyInWays12, showElement } from '../ui.js';

const NEW_DASHBOARD = { name: 'Monthly sales', description: 'Created from hardcoded JSON on the page', tags: 'poc' };

// Way 1: the OSOS "Add Dashboard" dialog. It resolves with the new id, or null when the user cancels.
function createWithOsosDialog() {
  return new Promise(resolve => {
    const dialog = el('osos-create-dashboard');
    dialog.addEventListener('created', event => { dialog.remove(); resolve({ id: event.detail }); });
    dialog.addEventListener('cancelled', () => { dialog.remove(); resolve(null); });
    document.body.appendChild(dialog);
  });
}

const CREATE = {
  1: createWithOsosDialog,
  2: () => call('POST', '/my-api/dashboards', { ...NEW_DASHBOARD, moduleCode: state.module }),
  3: () => call('POST', '/my-api/own/dashboards', { ...NEW_DASHBOARD, moduleCode: 'SALES' }),
};

export async function createDashboard() {
  try {
    const created = await CREATE[state.way]();
    if (created?.id) log(`Created ${created.code ?? ''} ${created.id}`);
    return created;
  } catch (error) {
    notify(error.message, 'error');
    return null;
  }
}

function publishState(dashboard) {
  if (dashboard.publishState !== 1) return 'Draft';
  const pending = (dashboard.currentVersion ?? 0) > (dashboard.publishedVersion ?? 0) ? ' · unpublished changes' : '';
  return `Published v${dashboard.publishedVersion}${pending}`;
}

export function openBuilder(id) {
  const builder = el('osos-dashboard-builder');
  builder.setAttribute('dashboard-id', id);
  // A number, not the attribute: dashboard-mode="2" arrives as the string '2' and Save / Save & Publish then do nothing.
  builder.dashboardMode = 2;
  builder.addEventListener('closed', () => showDashboards());
  builder.addEventListener('previewRequested', event => openViewer(event.detail));
  builder.addEventListener('cloned', event => openBuilder(event.detail));
  showElement(builder, text('dashboards'), () => showDashboards());
}

export function openViewer(id) {
  const viewer = el('osos-dashboard-viewer');
  viewer.setAttribute('dashboard-id', id);
  showElement(viewer, text('dashboards'), () => showDashboards());
}

export function showDashboards() {
  if (state.way === '3') return onlyInWays12();
  listPage({
    title: text('dashboards'),
    intro: state.way === '1'
      ? 'New opens the OSOS "Add Dashboard" dialog, then the builder. Add widgets, then Save ▾ → "Save and publish". Published dashboards appear in the Insight Hub.'
      : 'Way 2: New calls the host endpoint POST /my-api/dashboards (host makes the code and name), then the builder opens.',
    newLabel: text('addDashboard'),
    onNew: async () => {
      const created = await createDashboard();
      if (created?.id) openBuilder(created.id);
    },
    load: page => proxy('GET', `/dashboard/all?${pageQuery(page)}`),
    columns: [
      { title: 'Code', value: d => d.code },
      { title: 'Name', value: d => d.name },
      { title: 'Module', value: d => d.moduleCode },
      { title: 'Widgets', value: d => String(d.widgetCount ?? 0) },
      { title: 'State', value: publishState },
    ],
    actions: [
      { label: text('edit'), run: d => openBuilder(d.id), when: d => d.canEdit !== false },
      { label: text('view'), run: d => openViewer(d.id) },
    ],
    canRemove: d => d.canDelete !== false,
    remove: d => proxy('DELETE', `/dashboard/${d.id}`),
  });
}
