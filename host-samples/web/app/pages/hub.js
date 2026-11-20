import { call, proxy, pageQuery } from '../api.js';
import { text } from '../host-text.js';
import { MODULES, state } from '../state.js';
import { button, el, notify, pageHead, setPage, showElement } from '../ui.js';
import { createDashboard } from './dashboards.js';

// Where each way gets the Insight Hub list of one module.
const HUB_SOURCES = {
  1: (module, search) => proxy('GET', `/dashboard/hub?moduleCode=${module}&${pageQuery({ top: 50, skip: 0, search })}`, undefined, module),
  2: (module, search) => call('GET', `/my-api/hub?module=${module}&search=${encodeURIComponent(search)}`, undefined, module),
  3: (module, search) => call('GET', `/my-api/own/hub?module=${module}&search=${encodeURIComponent(search)}`, undefined, module),
};

// Published dashboards as cards, one section per module. GLOBAL dashboards come back for every module; show them once.
async function loadGroups(search) {
  const modules = state.way === '3' ? ['SALES'] : MODULES;
  const groups = new Map();
  const seen = new Set();
  for (const module of modules) {
    const page = await HUB_SOURCES[state.way](module, search);
    for (const item of page.items ?? []) {
      if (seen.has(item.id)) continue;
      seen.add(item.id);
      const group = item.moduleCode === 'GLOBAL' ? 'GLOBAL' : module;
      if (!groups.has(group)) groups.set(group, []);
      groups.get(group).push({ ...item, openModule: module });
    }
  }
  return groups;
}

function card(dashboard) {
  const version = dashboard.publishState === 1 ? `· v${dashboard.publishedVersion ?? 1}` : '';
  return el('button', { type: 'button', className: 'card', onclick: () => openDashboard(dashboard) },
    el('strong', {}, dashboard.name),
    el('span', { className: 'muted' }, dashboard.description || ''),
    el('small', {}, `${dashboard.code} · ${dashboard.widgetCount ?? 0} widget(s) ${version}`));
}

function openDashboard(dashboard) {
  state.elementModule = dashboard.openModule;
  const viewer = el('osos-dashboard-viewer');
  viewer.setAttribute('dashboard-id', dashboard.id);
  showElement(viewer, text('hub'), () => showHub());
}

export async function showHub(search = '') {
  const searchBox = el('input', { type: 'search', placeholder: text('search'), className: 'search', value: search });
  searchBox.onchange = () => showHub(searchBox.value);
  const create = state.way === '3' ? button('Create dashboard (hardcoded JSON)', () => createDashboard().then(created => created && showHub())) : null;
  const body = el('div', {}, el('p', { className: 'muted' }, text('loading')));
  setPage(pageHead(text('hub'), searchBox, create), body);

  try {
    const groups = await loadGroups(search);
    if (!groups.size) {
      body.replaceChildren(el('div', { className: 'note' }, text('noDashboards')));
      return;
    }
    body.replaceChildren(...[...groups].map(([module, dashboards]) =>
      el('section', { className: 'hub-group' }, el('h3', {}, module), el('div', { className: 'cards' }, dashboards.map(card)))));
  } catch (error) {
    body.replaceChildren();
    notify(error.message, 'error');
  }
}
