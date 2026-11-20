import { call } from './api.js';
import { installBridge } from './bridge.js';
import { text } from './host-text.js';
import { showAccess } from './pages/access.js';
import { showDatasets, showFilters, showHierarchies } from './pages/config-pages.js';
import { showConnections } from './pages/connections.js';
import { showDashboards } from './pages/dashboards.js';
import { showHub } from './pages/hub.js';
import { can, MODULES, state } from './state.js';
import { clearNotice, el, notify } from './ui.js';

const WAYS = {
  1: 'Way 1: every call of the page and the OSOS elements → host proxy /osos-dashboard/api/v1/embed/** → OSOS Dashboard service.',
  2: 'Way 2 (A + B): Insight Hub list and New dashboard → host endpoints /my-api/... (host logic + OsosDashboardClient). Everything else → host proxy.',
  3: 'Way 3: Insight Hub and viewer → host endpoints /my-api/own/... → host\'s own data in the OSOS JSON shape. No OSOS Dashboard service call.',
};

// The ERP "Dashboard Configuration" menu, plus the Insight Hub and the Access page. `needs` = capabilities that open it.
const PAGES = [
  { id: 'hub', show: () => showHub(), needs: ['Viewer'] },
  { group: 'config' },
  { id: 'dashboards', show: showDashboards, needs: ['Builder'] },
  { id: 'datasets', show: showDatasets, needs: ['DatasetAdmin'] },
  { id: 'hierarchies', show: showHierarchies, needs: ['DatasetAdmin'] },
  { id: 'filters', show: showFilters, needs: ['Builder'] },
  { id: 'connections', show: showConnections, needs: ['DatasetAdmin'] },
  { id: 'access', show: showAccess, needs: ['DatasetAdmin'] },
];

const allowed = () => PAGES.filter(page => page.id && can(...page.needs));

function renderMenu() {
  const visible = allowed();
  const hasConfigPages = visible.some(page => page.id !== 'hub');
  const items = PAGES.filter(page => (page.group && hasConfigPages) || visible.includes(page)).map(page => page.group
    ? el('p', { className: 'menu-group' }, text(page.group))
    : el('button', { type: 'button', className: page.id === state.page ? 'active' : '', onclick: () => show(page.id) }, text(page.id)));
  document.getElementById('menu').replaceChildren(...items);
}

function show(pageId) {
  const page = allowed().find(p => p.id === pageId) ?? allowed()[0];
  state.page = page.id;
  state.elementModule = state.module;
  location.hash = `${state.way}-${state.page}-${state.module}`;
  clearNotice();
  renderMenu();
  Promise.resolve(page.show()).catch(error => notify(error.message, 'error'));
}

function selectWay(way) {
  state.way = way;
  document.querySelectorAll('input[name=way]').forEach(input => { input.checked = input.value === way; });
  document.getElementById('flow').textContent = WAYS[way];
  show(state.page);
}

function describeUser(user) {
  const attributes = Object.entries(user.attributes ?? {}).map(([name, values]) => `${name}=${values.join(',')}`).join(' ');
  return `${user.name} · roles ${user.roles.join(', ')} · ${user.capabilities.join(', ')}${attributes ? ' · ' + attributes : ''}`;
}

function setUpHeader(host) {
  document.querySelectorAll('[data-text]').forEach(node => { node.textContent = text(node.dataset.text); });
  document.getElementById('host').textContent = `${host.name} · tenant ${host.tenant} · ${describeUser(host.user)}`;

  const userSwitch = document.getElementById('user-switch');
  userSwitch.replaceChildren(...host.users.map(user => el('option', { value: user.id, selected: user.id === host.user.id }, user.name)));
  userSwitch.onchange = async () => {
    await call('POST', '/my-api/session/user', { userId: userSwitch.value });
    location.reload();
  };

  const moduleSwitch = document.getElementById('module-switch');
  moduleSwitch.value = state.module;
  moduleSwitch.onchange = () => { state.module = moduleSwitch.value; show(state.page); };

  const language = document.getElementById('language-switch');
  language.textContent = text('language');
  language.onclick = () => {
    const url = new URL(location.href);
    if (state.arabic) url.searchParams.delete('lang'); else url.searchParams.set('lang', 'ar');
    location.href = url.toString();
  };

  const theme = document.getElementById('theme-switch');
  const root = document.documentElement;
  const paintThemeButton = () => { theme.textContent = root.classList.contains('host-theme') ? text('themeOff') : text('theme'); };
  paintThemeButton();
  theme.onclick = () => {
    const on = root.classList.toggle('host-theme');
    if (on) root.setAttribute('data-theme', 'custom'); else root.removeAttribute('data-theme');
    try { localStorage.setItem('poc.theme', on ? 'host' : 'osos'); } catch { /* storage blocked */ }
    paintThemeButton();
  };
}

async function start() {
  installBridge();
  const [hashWay, hashPage, hashModule] = location.hash.slice(1).split('-');
  if (WAYS[hashWay]) state.way = hashWay;
  if (hashPage) state.page = hashPage;
  if (MODULES.includes(hashModule)) state.module = hashModule;

  const host = await call('GET', '/my-api/host');
  state.user = host.user;
  setUpHeader(host);
  // boot.js loads the bundle asynchronously. Listeners on an element must be added after the element is defined,
  // so the bundle's own listener (which turns a Promise passed to reply() into an Observable) runs first.
  await customElements.whenDefined('osos-access');
  document.querySelectorAll('input[name=way]').forEach(input => { input.onchange = () => selectWay(input.value); });
  selectWay(state.way);
}

start().catch(error => notify(`The host did not answer: ${error.message}`, 'error'));
