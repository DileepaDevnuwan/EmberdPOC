import { call, log, PROXY } from './api.js';
import { state } from './state.js';

// Way 3 answers the viewer's five calls from the host's own endpoints. Anything else is not handled in Way 3.
const OWN_ROUTES = [
  [/^GET \/dashboard\/charttemplates$/, () => '/chart-templates'],
  [/^GET \/dashboard\/([0-9a-f-]{36})\?editMode=false$/, m => `/dashboards/${m[1]}`],
  [/^GET \/dashboard\/([0-9a-f-]{36})\/assigned-filters$/, m => `/dashboards/${m[1]}/filters`],
  [/^GET \/dashboard\/exports$/, () => '/exports'],
  [/^POST \/dashboard\/widgets\/([0-9a-f-]{36})\/data$/, m => `/widgets/${m[1]}/data`],
];

function ownRoute(method, path) {
  for (const [pattern, target] of OWN_ROUTES) {
    const match = `${method} ${path}`.match(pattern);
    if (match) return '/my-api/own' + target(match);
  }
  return null;
}

function targetUrl(method, path) {
  return state.way === '3' ? ownRoute(method, path) : `${PROXY}${path}`;
}

// Every OSOS element asks the host for its data with an 'osos-request' event; the host decides where it goes.
export function installBridge() {
  document.addEventListener('osos-request', async event => {
    const { method, path, body, reply, fail } = event.detail;
    const url = targetUrl(method, path);
    if (!url) {
      log(`NOT HANDLED by the host: ${method} ${path}`);
      fail({ status: 501, error: { message: `The host does not handle ${method} ${path} in Way ${state.way}.` } });
      return;
    }
    try {
      if (path.split('?')[0].endsWith('/download')) {
        log(`${method} ${url}`);
        reply(await fetch(url, { credentials: 'same-origin', headers: { 'X-Dashboard-Module': state.elementModule } }));
        return;
      }
      reply(await call(method, url, body, state.elementModule));
    } catch (error) {
      fail({ status: error.status ?? 0, error: error.data ?? { message: error.message } });
    }
  });
}
