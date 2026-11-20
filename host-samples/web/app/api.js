import { state } from './state.js';

export const PROXY = '/osos-dashboard/api/v1/embed';

const SECRET_KEYS = /pass(word)?|secret|token|key/i;

// Never show passwords, secrets or tokens in the call log.
export function safeForLog(body) {
  return JSON.stringify(body, (name, value) => (SECRET_KEYS.test(name) ? '***' : value)).slice(0, 200);
}

export function log(line) {
  const out = document.getElementById('log');
  out.textContent = `${new Date().toLocaleTimeString()}  [Way ${state.way}]  ${line}\n` + out.textContent;
}

function parse(text) {
  try { return JSON.parse(text); } catch { return { message: text }; }
}

export function errorText(data, status) {
  const firstError = data?.errors && Object.values(data.errors).flat()[0];
  return data?.message ?? firstError ?? data?.detail ?? data?.error ?? data?.title ?? `HTTP ${status}`;
}

export async function call(method, url, body, module = state.module) {
  log(`${method} ${url}${body === undefined ? '' : '  ' + safeForLog(body)}`);
  const response = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json', Accept: 'application/json', 'X-Dashboard-Module': module },
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  const data = text ? parse(text) : null;
  if (!response.ok) {
    throw Object.assign(new Error(errorText(data, response.status)), { status: response.status, data });
  }
  return data;
}

export const proxy = (method, path, body, module) => call(method, `${PROXY}${path}`, body, module);

// OData paging and search for the Dashboard list endpoints: $top, $skip, $count and contains(tolower(field),'text').
export function pageQuery({ top, skip, search, searchField = 'name', orderBy = 'CreatedDate desc' }) {
  const query = new URLSearchParams({ $top: top, $skip: skip, $count: 'true', $orderby: orderBy });
  const text = search?.trim().toLowerCase();
  if (text) query.set('$filter', `contains(tolower(${searchField}),'${text.replaceAll("'", "''")}')`);
  return query.toString();
}
