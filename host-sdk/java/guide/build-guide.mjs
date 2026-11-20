import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const catalog = JSON.parse(readFileSync(join(here, '..', '..', 'catalog', 'endpoints.json'), 'utf8'));

const usedBy = {
  requestToken: 'Library (server side)',
  getConfig: 'Elements (start-up)',
  getMyCapabilities: 'Your menu, Access page (6.6)',
  listModules: 'Your page (module picker)',
  seedModules: 'Setup (step 0)',
  listDataSources: 'Data connections (6.4)',
  deleteDataSource: 'Data connections (6.4)',
  testDataSource: 'Data connections (6.4)',
  listDataSourceTypes: 'osos-data-sources',
  getDataSource: 'osos-data-sources',
  createDataSource: 'osos-data-sources',
  updateDataSource: 'osos-data-sources',
  testDataSourceSettings: 'osos-data-sources',
  listDataSourceObjects: 'osos-data-sources, osos-dataset-form',
  listDataSourceColumns: 'osos-data-sources, osos-dataset-form',
  listDataSourceRelationships: 'osos-data-sources, osos-dataset-form',
  previewDataSourceObject: 'osos-data-sources, osos-dataset-form',
  getDataSourcePermissions: 'osos-data-sources',
  saveDataSourcePermissions: 'osos-data-sources',
  renderQueryDesign: 'osos-dataset-form (query designer)',
  validateQueryFormula: 'osos-dataset-form (query designer)',
  previewDataSourceQuery: 'osos-dataset-form (query designer)',
  describeDataSourceQuery: 'osos-dataset-form (query designer)',
  listDatasets: 'Your page (6.3), builder, Access page',
  getDataset: 'osos-dataset-form, builder, Access page',
  deleteDataset: 'Your page (6.3)',
  detectDatasetFields: 'osos-dataset-form',
  saveNewDataset: 'osos-dataset-form',
  saveExistingDataset: 'osos-dataset-form',
  getDatasetDropdownOptions: 'osos-dataset-form, osos-filter-form',
  listFilters: 'Your page (6.5), builder',
  getFilter: 'osos-filter-form',
  createFilter: 'osos-filter-form',
  updateFilter: 'osos-filter-form',
  deleteFilter: 'Your page (6.5)',
  getFilterDropdownOptions: 'viewer (filter bar)',
  getFilterDropdownValues: 'viewer (filter bar)',
  getDatasetDropdownValues: 'builder, viewer',
  getWidgetHierarchyFieldMap: 'builder, viewer (hierarchy drill)',
  listActiveHierarchies: 'builder, viewer (hierarchy drill)',
  listHierarchies: 'Your page (6.5)',
  getHierarchy: 'osos-hierarchy-form',
  createHierarchy: 'osos-hierarchy-form',
  updateHierarchy: 'osos-hierarchy-form',
  deleteHierarchy: 'Your page (6.5)',
  validateDatasetHierarchyLink: 'osos-hierarchy-form',
  getDashboard: 'builder, viewer',
  createDashboard: 'osos-create-dashboard',
  updateDashboard: 'builder',
  deleteDashboard: 'Your page (6.2)',
  cloneDashboard: 'osos-create-dashboard, builder',
  saveDashboardLayout: 'builder',
  checkDashboardNameExists: 'osos-create-dashboard',
  publishDashboard: 'builder (Publish)',
  getAssignedFilters: 'builder',
  saveAssignedFilters: 'builder',
  listChartTemplates: 'builder (widget library)',
  addWidget: 'builder',
  updateWidget: 'builder',
  deleteWidget: 'builder',
  getWidgetData: 'viewer, builder',
  drillDownWidget: 'viewer',
  getWidgetDrillableFields: 'viewer',
  crossDrillDownWidget: 'viewer',
  createExport: 'viewer (Export)',
  listMyExports: 'viewer (export tray)',
  getExport: 'viewer (export tray)',
  downloadExport: 'viewer (export tray)',
  dismissExport: 'viewer (export tray)',
  getPrincipalAccess: 'Access page (6.6)',
  savePrincipalAccess: 'Access page (6.6)',
  getInsightHub: 'Your page (6.1)',
  listAllDashboards: 'Your page (6.2), Access page',
  listPublishedDashboards: 'Your page (optional published list)',
};

const cell = text => String(text).replace(/\|/g, '\\|');
const lines = [];
let area = null;
for (const endpoint of catalog) {
  if (endpoint.area !== area) {
    area = endpoint.area;
    lines.push('', `### ${area}`, '', '| Java method | Method | Path | Capability | Module | Used by |', '| --- | --- | --- | --- | --- | --- |');
  }
  lines.push(`| \`${endpoint.name}\` | ${endpoint.method} | \`${cell(endpoint.path)}\` | ${cell(endpoint.capability ?? '')} | ${endpoint.needsModuleHeader ? '✓' : ''} | ${cell(usedBy[endpoint.name] ?? '—')} |`);
}

const unknown = Object.keys(usedBy).filter(name => !catalog.some(endpoint => endpoint.name === name));
if (unknown.length) throw new Error(`Not in the catalog: ${unknown.join(', ')}`);

const guide = readFileSync(join(here, 'head.md'), 'utf8') + lines.join('\n') + '\n' + readFileSync(join(here, 'tail.md'), 'utf8');
writeFileSync(join(here, '..', 'OPTION-B-GUIDE.md'), guide);
console.log(`endpoints: ${catalog.length}, used by screens: ${Object.keys(usedBy).length}`);
