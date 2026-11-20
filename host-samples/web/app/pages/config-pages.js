import { pageQuery, proxy } from '../api.js';
import { text } from '../host-text.js';
import { state } from '../state.js';
import { el, listPage, notify, onlyInWays12, showElement } from '../ui.js';

const status = row => (row.status === 0 || row.isActive === true ? 'Active' : 'Inactive');

// Datasets, Filtering and Hierarchy share one pattern: the host lists rows, the OSOS form element creates, edits and views.
const CONFIG_PAGES = {
  datasets: {
    title: 'datasets',
    path: '/dashboard-datasets',
    element: 'osos-dataset-form',
    idAttribute: 'dataset-id',
    newLabel: 'addDataset',
    columns: [
      { title: 'Code', value: d => d.code },
      { title: 'Name', value: d => d.name },
      { title: 'Module', value: d => d.moduleScope ?? 'ALL' },
      { title: 'Fields', value: d => String(d.fieldsCount ?? d.fields?.length ?? 0) },
      { title: 'Status', value: status },
    ],
  },
  filters: {
    title: 'filters',
    path: '/dashboard-filters',
    element: 'osos-filter-form',
    idAttribute: 'filter-id',
    newLabel: 'addFilter',
    columns: [
      { title: 'Code', value: f => f.code },
      { title: 'Name', value: f => f.displayName || f.name },
      { title: 'Module', value: f => f.moduleScope ?? 'ALL' },
      { title: 'Behaviour', value: f => f.filterBehavior },
      { title: 'Status', value: status },
    ],
  },
  hierarchies: {
    title: 'hierarchies',
    path: '/dashboard/semantic/hierarchies',
    element: 'osos-hierarchy-form',
    idAttribute: 'hierarchy-id',
    nameField: 'hierarchyName',
    newLabel: 'addHierarchy',
    columns: [
      { title: 'Code', value: h => h.code },
      { title: 'Name', value: h => h.hierarchyName },
      { title: 'Module', value: h => h.module },
      { title: 'Status', value: status },
    ],
  },
};

function openForm(config, id, mode) {
  const form = el(config.element);
  if (id) form.setAttribute(config.idAttribute, id);
  form.setAttribute('mode', mode);
  const back = () => showConfigPage(config);
  form.addEventListener('saved', () => { notify('Saved.', 'ok'); back(); });
  form.addEventListener('cancelled', back);
  form.addEventListener('failed', event => notify(event.detail?.message ?? 'The form could not be saved.', 'error'));
  showElement(form, text(config.title), back);
}

function showConfigPage(config) {
  if (state.way === '3') return onlyInWays12();
  const nameField = config.nameField ?? 'name';
  listPage({
    title: text(config.title),
    nameField,
    newLabel: text(config.newLabel),
    onNew: () => openForm(config, null, 'create'),
    load: page => proxy('GET', `${config.path}?${pageQuery({ ...page, searchField: nameField })}`),
    columns: config.columns,
    actions: [
      { label: text('view'), run: row => openForm(config, row.id, 'view') },
      { label: text('edit'), run: row => openForm(config, row.id, 'update') },
    ],
    remove: row => proxy('DELETE', `${config.path}/${row.id}`),
  });
}

export const showDatasets = () => showConfigPage(CONFIG_PAGES.datasets);
export const showFilters = () => showConfigPage(CONFIG_PAGES.filters);
export const showHierarchies = () => showConfigPage(CONFIG_PAGES.hierarchies);
