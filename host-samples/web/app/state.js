export const MODULES = ['SALES', 'HR'];

export const state = {
  way: '1',
  page: 'hub',
  module: 'SALES',
  elementModule: 'SALES',
  user: null,
  arabic: document.documentElement.dir === 'rtl',
};

// TenantAdmin passes every check; other capabilities are not hierarchical (same rule as the Dashboard service).
export function can(...capabilities) {
  const mine = state.user?.capabilities ?? [];
  return mine.includes('TenantAdmin') || capabilities.some(capability => mine.includes(capability));
}
