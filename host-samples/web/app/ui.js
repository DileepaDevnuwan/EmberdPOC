import { text } from './host-text.js';

// Small DOM builder: el('button', { className: 'link', onclick }, 'Edit'). Text is always set as text, never as HTML.
export function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  for (const child of children.flat()) {
    if (child !== null && child !== undefined && child !== false) node.append(child);
  }
  return node;
}

export function setPage(...nodes) {
  document.getElementById('page').replaceChildren(...nodes.filter(Boolean));
}

export function pageHead(title, ...tools) {
  return el('div', { className: 'page-head' }, el('h2', {}, title), el('div', { className: 'tools' }, ...tools));
}

export function button(label, onclick, className = '') {
  return el('button', { type: 'button', className, onclick }, label);
}

export function notify(message, kind = 'info') {
  const box = document.getElementById('notice');
  box.className = `notice ${kind}`;
  box.replaceChildren(el('span', {}, message), button('×', clearNotice, 'link'));
  box.hidden = false;
}

export function clearNotice() {
  document.getElementById('notice').hidden = true;
}

// Replaces a row's action buttons with "Delete <name>? Yes / Cancel" and resolves the answer.
function confirmInRow(cell, question) {
  const previous = [...cell.childNodes];
  return new Promise(resolve => {
    const answer = value => { cell.replaceChildren(...previous); resolve(value); };
    cell.replaceChildren(el('span', { className: 'ask' }, question), button(text('yesDelete'), () => answer(true), 'danger small'), button(text('cancel'), () => answer(false), 'ghost small'));
  });
}

/**
 * A host list page: title, New button, search, table, paging and Delete with an in-row confirm.
 * config = { title, intro, newLabel, onNew, load({ top, skip, search }) -> { items, count }, columns, actions, remove }
 */
export function listPage(config) {
  const PAGE_SIZE = 10;
  let skip = 0;
  let search = '';

  const searchBox = el('input', { type: 'search', placeholder: text('search'), className: 'search' });
  const table = el('table', { className: 'grid' });
  const pager = el('div', { className: 'pager' });
  const newButton = config.onNew ? button(config.newLabel, config.onNew) : null;

  let typing;
  searchBox.oninput = () => {
    clearTimeout(typing);
    typing = setTimeout(() => { search = searchBox.value; skip = 0; load(); }, 350);
  };

  async function remove(row, cell) {
    const name = row[config.nameField ?? 'name'] ?? row.code;
    if (!(await confirmInRow(cell, `${text('delete')} "${name}"?`))) return;
    try {
      await config.remove(row);
      notify(`${text('deleted')} "${name}".`, 'ok');
      load();
    } catch (error) {
      notify(error.message, 'error');
    }
  }

  function renderRows(items) {
    const head = el('tr', {}, config.columns.map(column => el('th', {}, column.title)), el('th'));
    const rows = items.map(row => {
      const cell = el('td', { className: 'actions' });
      for (const action of config.actions ?? []) {
        if (!action.when || action.when(row)) cell.append(button(action.label, () => action.run(row), 'link'));
      }
      if (config.remove && (!config.canRemove || config.canRemove(row))) {
        cell.append(button(text('delete'), () => remove(row, cell), 'link danger-text'));
      }
      return el('tr', {}, config.columns.map(column => el('td', {}, column.value(row) ?? '')), cell);
    });
    if (!rows.length) rows.push(el('tr', {}, el('td', { colSpan: config.columns.length + 1, className: 'muted' }, text('noRows'))));
    table.replaceChildren(el('thead', {}, head), el('tbody', {}, rows));
  }

  function renderPager(count) {
    const pages = Math.max(1, Math.ceil(count / PAGE_SIZE));
    const current = Math.floor(skip / PAGE_SIZE) + 1;
    const previous = button('‹', () => { skip -= PAGE_SIZE; load(); }, 'ghost small');
    const next = button('›', () => { skip += PAGE_SIZE; load(); }, 'ghost small');
    previous.disabled = current <= 1;
    next.disabled = current >= pages;
    pager.replaceChildren(el('span', { className: 'muted' }, `${count} ${text('rows')} · ${text('page')} ${current} / ${pages}`), previous, next);
  }

  async function load() {
    table.replaceChildren(el('tbody', {}, el('tr', {}, el('td', { className: 'muted' }, text('loading')))));
    try {
      const page = await config.load({ top: PAGE_SIZE, skip, search });
      renderRows(page.items ?? []);
      renderPager(page.count ?? 0);
    } catch (error) {
      table.replaceChildren();
      notify(error.message, 'error');
    }
  }

  setPage(
    pageHead(config.title, searchBox, newButton),
    config.intro ? el('p', { className: 'muted' }, config.intro) : null,
    table,
    pager,
  );
  load();
}

export function onlyInWays12() {
  setPage(el('div', { className: 'note' }, text('onlyWays12')));
}

// Mounts one OSOS element under a host "Back" button.
export function showElement(element, backLabel, onBack) {
  setPage(el('div', { className: 'page-head' }, button(`‹ ${backLabel}`, onBack, 'ghost')), element);
}
