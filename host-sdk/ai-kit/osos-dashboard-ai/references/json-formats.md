## Every screen: start-up

Used by: All elements, once per page load.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| getConfig | `GET /config` | `getConfig` |
| getMyCapabilities | `GET /me/capabilities` | `getMyCapabilities` |
| listModules | `GET /modules` | `listModules` |

### getConfig · `GET /config`

Response 200:

```json
{
  "hostingMode": "Shared",
  "licenceId": "LIC-001",
  "expiresAt": "2027-12-31T00:00:00+00:00",
  "inGracePeriod": false,
  "features": {
    "builder": true,
    "connectors": true,
    "mySql": true,
    "rowSecurity": true,
    "export": true,
    "ai": false,
    "ososDatasets": false
  },
  "limits": {"maxUsers":100,"maxDashboards":50},
  "defaultModule": "SALES",
  "modules": [{"code":"SALES","name":"Sales","isDefault":true}]
}
```

### getMyCapabilities · `GET /me/capabilities`

Response 200:

```json
{
  "userId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "callType": "External",
  "roles": ["SALES_MANAGER"],
  "capabilities": ["Viewer","Builder"]
}
```

### listModules · `GET /modules`

Response 200:

```json
[{"code":"SALES","name":"Sales","isDefault":true,"isActive":true,"sortOrder":1}]
```

## Insight Hub (your list page)

Used by: Your own page; you call it, then open the viewer by id.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| getInsightHub | `GET /dashboard/hub` | `getInsightHub` |

### getInsightHub · `GET /dashboard/hub`

Query: `moduleCode` (required), `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 1,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": false,
      "canDelete": false,
      "canClone": false,
      "isOwner": false,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

## Dashboard viewer

Used by: BundleJs `<osos-dashboard-viewer>` · npm `DashboardViewerPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listChartTemplates | `GET /dashboard/charttemplates` | `listChartTemplates` |
| getDashboard | `GET /dashboard/{id}` | `getDashboard` |
| getAssignedFilters | `GET /dashboard/{id}/assigned-filters` | `getAssignedFilters` |
| getWidgetData | `POST /dashboard/widgets/{id}/data` | `getWidgetData` |
| getFilterDropdownOptions | `GET /dashboard-filters/{id}/dropdown-options` | `getFilterDropdownOptions` |
| getFilterDropdownValues | `GET /dashboard-filters/{id}/dropdown-values` | `getFilterDropdownValues` |
| getWidgetDrillableFields | `GET /dashboard/widgets/{id}/drillable-fields` | `getWidgetDrillableFields` |
| drillDownWidget | `POST /dashboard/widgets/{id}/drilldown` | `drillDownWidget` |
| listActiveHierarchies | `GET /dashboard/semantic/hierarchies/active` | `listActiveHierarchies` |
| getWidgetHierarchyFieldMap | `GET /dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map` | `getWidgetHierarchyFieldMap` |
| crossDrillDownWidget | `POST /dashboard/widgets/{id}/crossdrilldown` | `crossDrillDownWidget` |

### listChartTemplates · `GET /dashboard/charttemplates`

Response 200:

```json
[
  {
    "id": 1,
    "code": "BAR_VERTICAL",
    "displayName": "Bar",
    "category": "Bar",
    "iconClass": null,
    "optionTemplate": "{}",
    "requiredFields": "[\"labelField\",\"valueField\"]",
    "optionalFields": null,
    "dataShape": 0,
    "supportsDrillDown": true,
    "supportsSharedHierarchyDrillDown": true,
    "supportsCustomLevelDrillDown": false,
    "requiresGroupingForDrillDown": false,
    "supportsStackedGrouping": false,
    "limitPolicy": 1,
    "aggregationPushdown": true,
    "isActive": true,
    "sortOrder": 1
  }
]
```

### getDashboard · `GET /dashboard/{id}`

Query: `editMode` (required).

Response 200:

```json
{
  "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": true,
  "isDefault": false,
  "isChild": false,
  "parentDashboardId": null,
  "tags": "sales",
  "publishState": 1,
  "currentVersion": 2,
  "publishedVersion": 2,
  "layout": {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
    "gridColumns": 12,
    "rowHeightPx": 100,
    "version": 2
  },
  "widgets": [
    {
      "id": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
      "title": "Sales by region",
      "chartTemplateCode": "BAR_VERTICAL",
      "widgetMode": 0,
      "queryId": null,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
      "widgetFormatJson": "{}",
      "metricId": null,
      "dimensionField": null,
      "displayOrder": 0,
      "refreshIntervalSeconds": null,
      "drillDownEnabled": false,
      "drillConfigs": [],
      "hierarchyId": null,
      "allowedPivotHierarchies": null,
      "allowMultiAxis": false,
      "allowCommonFilter": true
    }
  ],
  "permissions": [
    {
      "id": "aa11bb22-cc33-4d44-8e55-ff6677889900",
      "principalType": 1,
      "principalId": "SALES_MANAGER",
      "grant": "100000",
      "grantedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
    }
  ],
  "canEdit": true,
  "canClone": true,
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:30:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
}
```

### getAssignedFilters · `GET /dashboard/{id}/assigned-filters`

Response 200:

```json
[
  {
    "filterName": "Region",
    "displayName": "Region",
    "filterBehavior": "multiselect",
    "valueType": 4,
    "resolvedDefaultValue": null,
    "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "dropdownSqlQuery": null,
    "displayOrder": 0,
    "renderMode": null,
    "quickPresetsJson": null,
    "defaultPreset": null,
    "filterId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
  }
]
```

### getWidgetData · `POST /dashboard/widgets/{id}/data`

Request body:

```json
{
  "runtimeFilters": [{"field":"Region","operator":"=","value":"GCC"}],
  "page": 1,
  "pageSize": 0,
  "preview": false
}
```

Response 200:

```json
{
  "rawRows": [],
  "xyPayload": {"labels":["Muscat","Sohar"],"values":[91000,58000],"kpi":149000},
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

### getFilterDropdownOptions · `GET /dashboard-filters/{id}/dropdown-options`

Query: `search`, `skip`, `take`, `values`.

Response 200:

```json
{"items":[{"value":"GCC","label":"GCC"}],"hasMore":true}
```

### getFilterDropdownValues · `GET /dashboard-filters/{id}/dropdown-values`

Response 200:

```json
[{"value":"GCC","label":"GCC"}]
```

### getWidgetDrillableFields · `GET /dashboard/widgets/{id}/drillable-fields`

Response 200:

```json
[{"name":"Country","alias":"Country","dataType":"String","isNumeric":false}]
```

### drillDownWidget · `POST /dashboard/widgets/{id}/drilldown`

Request body:

```json
{"clickedValue":"GCC","drillStack":[],"page":null,"pageSize":null}
```

Response 200:

```json
{
  "rawRows": [],
  "xyPayload": {"labels":["Muscat","Sohar"],"values":[91000,58000],"kpi":149000},
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

### listActiveHierarchies · `GET /dashboard/semantic/hierarchies/active`

Query: `module`.

Response 200:

```json
[
  {
    "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
    "code": "HIER_LOCATION",
    "hierarchyName": "Location",
    "module": "GLOBAL",
    "isActive": true,
    "status": 0,
    "createdDate": "2026-11-19T08:00:00+00:00",
    "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "updatedDate": "2026-11-19T08:00:00+00:00",
    "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "levels": [
      {
        "level": 1,
        "displayName": "Region",
        "dimensionColumn": "Region",
        "datasetParameter": null
      }
    ],
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "description": null
  }
]
```

### getWidgetHierarchyFieldMap · `GET /dashboard/widgets/{id}/hierarchies/{hierarchyId}/field-map`

Response 200:

```json
{
  "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
  "hierarchyId": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "hierarchyName": "Location",
  "levels": [
    {
      "levelId": "0b1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e",
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "resolvedFieldName": "Region",
      "isResolved": true,
      "source": "Dataset"
    }
  ],
  "candidateFields": []
}
```

### crossDrillDownWidget · `POST /dashboard/widgets/{id}/crossdrilldown`

Request body:

```json
{
  "drillMode": 0,
  "drillState": {
    "datasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "activeHierarchyId": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
    "activeDrillLevel": 1,
    "activeDrillPath": ["GCC"],
    "frozenHierarchies": [],
    "secondaryHierarchyId": null,
    "secondaryDrillLevel": 0,
    "dashboardFilters": {},
    "dashboardWidgetFilters": []
  }
}
```

Response 200:

```json
{
  "rawRows": [],
  "xyPayload": {"labels":["Muscat","Sohar"],"values":[91000,58000],"kpi":149000},
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

## Export (inside the viewer)

Used by: Export button and export tray of the viewer.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| createExport | `POST /dashboard/{id}/exports` | `createExport` |
| listMyExports | `GET /dashboard/exports` | `listMyExports` |
| getExport | `GET /dashboard/exports/{jobId}` | `getExport` |
| downloadExport | `GET /dashboard/exports/{jobId}/download` | `downloadExport` |
| dismissExport | `DELETE /dashboard/exports/{jobId}` | `dismissExport` |

### createExport · `POST /dashboard/{id}/exports`

Request body:

```json
{
  "format": 1,
  "fullDashboard": true,
  "widgetIds": null,
  "runtimeFilters": [],
  "widgetFilters": null,
  "filterSummary": [{"label":"Region","value":"GCC"}],
  "excel": null,
  "pdf": {"paperSize":"A4","orientation":"Landscape"},
  "png": null,
  "widgetImages": null,
  "language": "en-US"
}
```

Response 202:

```json
{
  "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "dashboardName": "Sales overview",
  "format": 0,
  "status": 0,
  "progressCurrent": 0,
  "progressTotal": 1,
  "progressMessage": null,
  "fileName": null,
  "fileSizeBytes": null,
  "requestedAt": "2026-11-19T09:00:00+00:00",
  "completedAt": null,
  "expiresAt": null,
  "isTruncated": false,
  "truncations": [],
  "errorMessage": null
}
```

### listMyExports · `GET /dashboard/exports`

Response 200:

```json
[
  {
    "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "dashboardName": "Sales overview",
    "format": 0,
    "status": 0,
    "progressCurrent": 0,
    "progressTotal": 1,
    "progressMessage": null,
    "fileName": null,
    "fileSizeBytes": null,
    "requestedAt": "2026-11-19T09:00:00+00:00",
    "completedAt": null,
    "expiresAt": null,
    "isTruncated": false,
    "truncations": [],
    "errorMessage": null
  }
]
```

### getExport · `GET /dashboard/exports/{jobId}`

Response 200:

```json
{
  "id": "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f",
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "dashboardName": "Sales overview",
  "format": 0,
  "status": 2,
  "progressCurrent": 1,
  "progressTotal": 1,
  "progressMessage": null,
  "fileName": "Sales overview.pdf",
  "fileSizeBytes": 48211,
  "requestedAt": "2026-11-19T09:00:00+00:00",
  "completedAt": "2026-11-19T09:00:05+00:00",
  "expiresAt": "2026-11-20T09:00:05+00:00",
  "isTruncated": false,
  "truncations": [],
  "errorMessage": null
}
```

### downloadExport · `GET /dashboard/exports/{jobId}/download`

Response: the file itself (binary), with `Content-Type` and `Content-Disposition: attachment; filename=...`.

### dismissExport · `DELETE /dashboard/exports/{jobId}`

Response 204: empty body.

## Create dashboard dialog

Used by: BundleJs `<osos-create-dashboard>` · npm `AddDashboardDialogComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listModules | `GET /modules` | `listModules` |
| listFilters | `GET /dashboard-filters` | `listFilters` |
| listAllDashboards | `GET /dashboard/all` | `listAllDashboards` |
| checkDashboardNameExists | `GET /dashboard/validator/name/{name}` | `checkDashboardNameExists` |
| createDashboard | `POST /dashboard` | `createDashboard` |
| cloneDashboard | `POST /dashboard/child` | `cloneDashboard` |

### listModules · `GET /modules`

Response 200:

```json
[{"code":"SALES","name":"Sales","isDefault":true,"isActive":true,"sortOrder":1}]
```

### listFilters · `GET /dashboard-filters`

Query: `moduleScope`, `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
      "code": "REGION",
      "name": "Region",
      "displayName": "Region",
      "description": null,
      "moduleScope": "SALES",
      "valueType": 4,
      "filterBehavior": "multiselect",
      "defaultStringValue": null,
      "defaultNumberValue": null,
      "defaultBoolValue": null,
      "defaultDropdownValue": null,
      "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "dropdownSqlQuery": null,
      "dateDefaultMode": 0,
      "dateRelativePreset": null,
      "dateOffsetExpression": null,
      "dateCustomFrom": null,
      "dateCustomTo": null,
      "status": 0,
      "renderMode": null,
      "quickPresetsJson": null,
      "defaultPreset": null,
      "dateCustomFromAnchor": null,
      "dateCustomToAnchor": null,
      "dropdownValueField": "Region",
      "dropdownLabelField": "Region",
      "isActive": true,
      "isDeleted": false
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### listAllDashboards · `GET /dashboard/all`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 0,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": true,
      "canDelete": true,
      "canClone": true,
      "isOwner": true,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### checkDashboardNameExists · `GET /dashboard/validator/name/{name}`

Query: `excludeId`.

Response 200:

```json
false
```

### createDashboard · `POST /dashboard`

Request body:

```json
{
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": false,
  "isDefault": false,
  "tags": "sales",
  "status": 0
}
```

Response 201:

```json
"9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5"
```

### cloneDashboard · `POST /dashboard/child`

Request body:

```json
{
  "parentDashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "name": "Sales overview (copy)",
  "code": "SALES_OVERVIEW_COPY",
  "description": null,
  "tags": null
}
```

Response 201:

```json
"b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e"
```

## Dashboard builder

Used by: BundleJs `<osos-dashboard-builder>` · npm `DashboardBuilderPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| getDashboard | `GET /dashboard/{id}` | `getDashboard` |
| listChartTemplates | `GET /dashboard/charttemplates` | `listChartTemplates` |
| listDatasets | `GET /dashboard-datasets` | `listDatasets` |
| getDataset | `GET /dashboard-datasets/{id}` | `getDataset` |
| getDatasetDropdownValues | `GET /dashboard-datasets/{id}/dropdown-values` | `getDatasetDropdownValues` |
| listFilters | `GET /dashboard-filters` | `listFilters` |
| getAssignedFilters | `GET /dashboard/{id}/assigned-filters` | `getAssignedFilters` |
| listActiveHierarchies | `GET /dashboard/semantic/hierarchies/active` | `listActiveHierarchies` |
| checkDashboardNameExists | `GET /dashboard/validator/name/{name}` | `checkDashboardNameExists` |
| updateDashboard | `PUT /dashboard/{id}` | `updateDashboard` |
| addWidget | `POST /dashboard/widgets` | `addWidget` |
| updateWidget | `PUT /dashboard/widgets/{id}` | `updateWidget` |
| deleteWidget | `DELETE /dashboard/widgets/{id}` | `deleteWidget` |
| getWidgetData | `POST /dashboard/widgets/{id}/data` | `getWidgetData` |
| saveDashboardLayout | `PUT /dashboard/{id}/layout` | `saveDashboardLayout` |
| saveAssignedFilters | `PUT /dashboard/{id}/assigned-filters` | `saveAssignedFilters` |
| publishDashboard | `POST /dashboard/{id}/publish` | `publishDashboard` |
| cloneDashboard | `POST /dashboard/child` | `cloneDashboard` |

### getDashboard · `GET /dashboard/{id}`

Query: `editMode` (required).

Response 200:

```json
{
  "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": true,
  "isDefault": false,
  "isChild": false,
  "parentDashboardId": null,
  "tags": "sales",
  "publishState": 1,
  "currentVersion": 2,
  "publishedVersion": 2,
  "layout": {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
    "gridColumns": 12,
    "rowHeightPx": 100,
    "version": 2
  },
  "widgets": [
    {
      "id": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
      "title": "Sales by region",
      "chartTemplateCode": "BAR_VERTICAL",
      "widgetMode": 0,
      "queryId": null,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
      "widgetFormatJson": "{}",
      "metricId": null,
      "dimensionField": null,
      "displayOrder": 0,
      "refreshIntervalSeconds": null,
      "drillDownEnabled": false,
      "drillConfigs": [],
      "hierarchyId": null,
      "allowedPivotHierarchies": null,
      "allowMultiAxis": false,
      "allowCommonFilter": true
    }
  ],
  "permissions": [
    {
      "id": "aa11bb22-cc33-4d44-8e55-ff6677889900",
      "principalType": 1,
      "principalId": "SALES_MANAGER",
      "grant": "100000",
      "grantedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
    }
  ],
  "canEdit": true,
  "canClone": true,
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:30:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
}
```

### listChartTemplates · `GET /dashboard/charttemplates`

Response 200:

```json
[
  {
    "id": 1,
    "code": "BAR_VERTICAL",
    "displayName": "Bar",
    "category": "Bar",
    "iconClass": null,
    "optionTemplate": "{}",
    "requiredFields": "[\"labelField\",\"valueField\"]",
    "optionalFields": null,
    "dataShape": 0,
    "supportsDrillDown": true,
    "supportsSharedHierarchyDrillDown": true,
    "supportsCustomLevelDrillDown": false,
    "requiresGroupingForDrillDown": false,
    "supportsStackedGrouping": false,
    "limitPolicy": 1,
    "aggregationPushdown": true,
    "isActive": true,
    "sortOrder": 1
  }
]
```

### listDatasets · `GET /dashboard-datasets`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getDataset · `GET /dashboard-datasets/{id}`

Response 200:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

### getDatasetDropdownValues · `GET /dashboard-datasets/{id}/dropdown-values`

Query: `valueField`, `labelField`.

Response 200:

```json
[{"value":"GCC","label":"GCC"}]
```

### listFilters · `GET /dashboard-filters`

Query: `moduleScope`, `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
      "code": "REGION",
      "name": "Region",
      "displayName": "Region",
      "description": null,
      "moduleScope": "SALES",
      "valueType": 4,
      "filterBehavior": "multiselect",
      "defaultStringValue": null,
      "defaultNumberValue": null,
      "defaultBoolValue": null,
      "defaultDropdownValue": null,
      "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "dropdownSqlQuery": null,
      "dateDefaultMode": 0,
      "dateRelativePreset": null,
      "dateOffsetExpression": null,
      "dateCustomFrom": null,
      "dateCustomTo": null,
      "status": 0,
      "renderMode": null,
      "quickPresetsJson": null,
      "defaultPreset": null,
      "dateCustomFromAnchor": null,
      "dateCustomToAnchor": null,
      "dropdownValueField": "Region",
      "dropdownLabelField": "Region",
      "isActive": true,
      "isDeleted": false
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getAssignedFilters · `GET /dashboard/{id}/assigned-filters`

Response 200:

```json
[
  {
    "filterName": "Region",
    "displayName": "Region",
    "filterBehavior": "multiselect",
    "valueType": 4,
    "resolvedDefaultValue": null,
    "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "dropdownSqlQuery": null,
    "displayOrder": 0,
    "renderMode": null,
    "quickPresetsJson": null,
    "defaultPreset": null,
    "filterId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
  }
]
```

### listActiveHierarchies · `GET /dashboard/semantic/hierarchies/active`

Query: `module`.

Response 200:

```json
[
  {
    "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
    "code": "HIER_LOCATION",
    "hierarchyName": "Location",
    "module": "GLOBAL",
    "isActive": true,
    "status": 0,
    "createdDate": "2026-11-19T08:00:00+00:00",
    "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "updatedDate": "2026-11-19T08:00:00+00:00",
    "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
    "levels": [
      {
        "level": 1,
        "displayName": "Region",
        "dimensionColumn": "Region",
        "datasetParameter": null
      }
    ],
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "description": null
  }
]
```

### checkDashboardNameExists · `GET /dashboard/validator/name/{name}`

Query: `excludeId`.

Response 200:

```json
false
```

### updateDashboard · `PUT /dashboard/{id}`

Request body:

```json
{
  "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "code": "SALES_OVERVIEW",
  "name": "Sales overview",
  "description": "Monthly sales",
  "moduleCode": "SALES",
  "isShared": false,
  "isDefault": false,
  "tags": "sales",
  "status": 0
}
```

Response 200:

```json
{}
```

### addWidget · `POST /dashboard/widgets`

Request body:

```json
{
  "widget": {
    "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
    "title": "Sales by region",
    "chartTemplateCode": "BAR_VERTICAL",
    "widgetMode": 0,
    "queryId": null,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
    "widgetFormatJson": null,
    "metricId": null,
    "dimensionField": null,
    "drillDownEnabled": false,
    "drillConfigs": null,
    "hierarchyId": null,
    "allowedPivotHierarchies": null,
    "allowMultiAxis": false,
    "allowCommonFilter": true,
    "limit": 10,
    "refreshIntervalSeconds": null
  }
}
```

Response 201:

```json
"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
```

### updateWidget · `PUT /dashboard/widgets/{id}`

Request body:

```json
{
  "widget": {
    "widgetId": "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
    "title": "Sales by region",
    "chartTemplateCode": "BAR_VERTICAL",
    "widgetMode": 0,
    "queryId": null,
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "widgetConfigJson": "{\"labelField\":\"Region\",\"valueField\":\"Amount\",\"groupByField\":\"Region\",\"aggregation\":\"SUM\",\"filters\":[],\"topN\":10,\"sortBy\":\"value\",\"sortDir\":\"desc\"}",
    "widgetFormatJson": null,
    "metricId": null,
    "dimensionField": null,
    "drillDownEnabled": false,
    "drillConfigs": null,
    "hierarchyId": null,
    "allowedPivotHierarchies": null,
    "allowMultiAxis": false,
    "allowCommonFilter": true,
    "limit": 10,
    "refreshIntervalSeconds": null
  }
}
```

Response 200:

```json
"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
```

### deleteWidget · `DELETE /dashboard/widgets/{id}`

Response 200:

```json
{"isDeleted":true}
```

### getWidgetData · `POST /dashboard/widgets/{id}/data`

Request body:

```json
{
  "runtimeFilters": [{"field":"Region","operator":"=","value":"GCC"}],
  "page": 1,
  "pageSize": 0,
  "preview": false
}
```

Response 200:

```json
{
  "rawRows": [],
  "xyPayload": {"labels":["Muscat","Sohar"],"values":[91000,58000],"kpi":149000},
  "metadata": {
    "dataShape": 0,
    "totalRows": 4,
    "executionMs": 35,
    "drillLevel": 0,
    "drillContext": [],
    "pageNumber": 0,
    "pageSize": 0,
    "totalPages": 0,
    "columnTotals": null,
    "refreshIntervalSeconds": null,
    "limitApplied": null,
    "effectiveLimit": 10,
    "valueIsPercent": false,
    "drillMode": 0,
    "crossHierarchyContext": null
  },
  "metricMeta": null
}
```

### saveDashboardLayout · `PUT /dashboard/{id}/layout`

Request body:

```json
{
  "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "layoutData": "[{\"widgetId\":\"1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d\",\"x\":0,\"y\":0,\"cols\":6,\"rows\":4}]",
  "gridColumns": 12,
  "rowHeightPx": 100,
  "version": 1
}
```

Response 200:

```json
{}
```

### saveAssignedFilters · `PUT /dashboard/{id}/assigned-filters`

Request body:

```json
[
  {
    "filterDefinitionId": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
    "displayOrder": 0,
    "defaultValueOverrideJson": null
  }
]
```

Response 200:

```json
true
```

### publishDashboard · `POST /dashboard/{id}/publish`

Request body:

```json
{"dashboardId":"9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5","changeNote":"Published"}
```

Response 200:

```json
{"versionNumber":1,"versionId":"e5f6a7b8-c9d0-4e1f-8a2b-3c4d5e6f7a8b"}
```

### cloneDashboard · `POST /dashboard/child`

Request body:

```json
{
  "parentDashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
  "name": "Sales overview (copy)",
  "code": "SALES_OVERVIEW_COPY",
  "description": null,
  "tags": null
}
```

Response 201:

```json
"b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e"
```

## Datasets (list + form)

Used by: Your list page · BundleJs `<osos-dataset-form>` · npm `DatasetFormPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listDatasets | `GET /dashboard-datasets` | `listDatasets` |
| deleteDataset | `DELETE /dashboard-datasets/{id}` | `deleteDataset` |
| getDataset | `GET /dashboard-datasets/{id}` | `getDataset` |
| listDataSources | `GET /data-sources` | `listDataSources` |
| listDataSourceObjects | `GET /data-sources/{id}/objects` | `listDataSourceObjects` |
| listDataSourceColumns | `GET /data-sources/{id}/columns` | `listDataSourceColumns` |
| listDataSourceRelationships | `GET /data-sources/{id}/relationships` | `listDataSourceRelationships` |
| previewDataSourceObject | `POST /data-sources/{id}/preview` | `previewDataSourceObject` |
| renderQueryDesign | `POST /data-source-queries/{id}/design/render` | `renderQueryDesign` |
| validateQueryFormula | `POST /data-source-queries/{id}/design/validate-formula` | `validateQueryFormula` |
| previewDataSourceQuery | `POST /data-source-queries/{id}/preview` | `previewDataSourceQuery` |
| describeDataSourceQuery | `POST /data-source-queries/{id}/describe` | `describeDataSourceQuery` |
| detectDatasetFields | `GET /dashboard-datasets/{id}/detect-fields` | `detectDatasetFields` |
| getDatasetDropdownOptions | `GET /dashboard-datasets/{id}/dropdown-options` | `getDatasetDropdownOptions` |
| saveNewDataset | `POST /dashboard-datasets/save` | `saveNewDataset` |
| saveExistingDataset | `PUT /dashboard-datasets/save` | `saveExistingDataset` |

### listDatasets · `GET /dashboard-datasets`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### deleteDataset · `DELETE /dashboard-datasets/{id}`

Response 200:

```json
true
```

### getDataset · `GET /dashboard-datasets/{id}`

Response 200:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

### listDataSources · `GET /data-sources`

Response 200:

```json
[
  {
    "id": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
    "name": "Sales DB",
    "type": 0,
    "host": "db.acme.local",
    "database": "sales",
    "status": 1,
    "lastTestedAt": "2026-11-19T08:00:00+00:00",
    "usageCount": 1,
    "isOwner": true
  }
]
```

### listDataSourceObjects · `GET /data-sources/{id}/objects`

Response 200:

```json
[{"schema":"public","name":"orders","kind":"Table"}]
```

### listDataSourceColumns · `GET /data-sources/{id}/columns`

Query: `schema`, `name` (required).

Response 200:

```json
[{"name":"amount","dataType":"numeric","isPrimaryKey":false,"isNullable":true}]
```

### listDataSourceRelationships · `GET /data-sources/{id}/relationships`

Response 200:

```json
[
  {
    "fromSchema": "public",
    "fromTable": "orders",
    "fromColumn": "customer_id",
    "toSchema": "public",
    "toTable": "customers",
    "toColumn": "id"
  }
]
```

### previewDataSourceObject · `POST /data-sources/{id}/preview`

Request body:

```json
{"schema":"public","name":"orders"}
```

Response 200:

```json
{"columns":[{"name":"amount","dataType":"numeric"}],"rows":[{"amount":120.5}]}
```

### renderQueryDesign · `POST /data-source-queries/{id}/design/render`

Request body:

```json
{"design":{"...":"query-builder design JSON"}}
```

Response 200:

```json
{"sql":"SELECT ...","errors":[]}
```

### validateQueryFormula · `POST /data-source-queries/{id}/design/validate-formula`

Request body:

```json
{"design":{"...":"design JSON"},"expression":"[amount] * 1.15","resultType":"Number"}
```

Response 200:

```json
{"valid":true,"message":null,"sql":"\"amount\" * 1.15"}
```

### previewDataSourceQuery · `POST /data-source-queries/{id}/preview`

Request body:

```json
{
  "sqlQuery": "SELECT region, SUM(amount) AS amount FROM orders GROUP BY region",
  "design": null,
  "parameters": []
}
```

Response 200:

```json
{
  "columns": [{"name":"region","clrType":"String","fieldType":"String"}],
  "rows": [{"region":"GCC","amount":1000}],
  "sql": "SELECT ..."
}
```

### describeDataSourceQuery · `POST /data-source-queries/{id}/describe`

Request body:

```json
{"sqlQuery":"SELECT region, amount FROM orders","design":null,"parameters":[]}
```

Response 200:

```json
{"columns":[{"name":"region","clrType":"String","fieldType":"String"}],"sql":"SELECT ..."}
```

### detectDatasetFields · `GET /dashboard-datasets/{id}/detect-fields`

Response 200:

```json
[
  {
    "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
    "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
    "fieldName": "Region",
    "displayName": "Region",
    "dataType": 0,
    "usageType": 1,
    "allowForXAxis": true,
    "allowForYAxis": false,
    "allowForZAxis": false,
    "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
    "description": null,
    "isCommonFilter": false,
    "commonFilterName": null,
    "filterBehavior": null,
    "dropdownDatasetId": null,
    "dropdownSqlQuery": null
  }
]
```

### getDatasetDropdownOptions · `GET /dashboard-datasets/{id}/dropdown-options`

Query: `valueField`, `labelField`, `search`, `skip`, `take`, `values`.

Response 200:

```json
{"items":[{"value":"GCC","label":"GCC"}],"hasMore":false}
```

### saveNewDataset · `POST /dashboard-datasets/save`

Request body:

```json
{
  "id": null,
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": "Order lines",
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", order_date AS \"OrderDate\", amount AS \"Amount\" FROM orders",
  "isActive": true,
  "fields": [
    {
      "id": null,
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": "String",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": ["=","!=","in"]
    },
    {
      "id": null,
      "fieldName": "OrderDate",
      "displayName": "Order date",
      "dataType": "Date",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": ["=",">=","<="]
    },
    {
      "id": null,
      "fieldName": "Amount",
      "displayName": "Amount",
      "dataType": "Number",
      "usageType": "Metric",
      "xAxis": false,
      "yAxis": true,
      "zAxis": false,
      "allowedOperators": ["=",">","<"]
    }
  ],
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null,
  "parameters": []
}
```

Response 200:

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

### saveExistingDataset · `PUT /dashboard-datasets/save`

Request body:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": "Order lines",
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT region AS \"Region\", order_date AS \"OrderDate\", amount AS \"Amount\" FROM orders",
  "isActive": true,
  "fields": [
    {
      "id": null,
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": "String",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": ["=","!=","in"]
    },
    {
      "id": null,
      "fieldName": "OrderDate",
      "displayName": "Order date",
      "dataType": "Date",
      "usageType": "Dimension",
      "xAxis": true,
      "yAxis": false,
      "zAxis": false,
      "allowedOperators": ["=",">=","<="]
    },
    {
      "id": null,
      "fieldName": "Amount",
      "displayName": "Amount",
      "dataType": "Number",
      "usageType": "Metric",
      "xAxis": false,
      "yAxis": true,
      "zAxis": false,
      "allowedOperators": ["=",">","<"]
    }
  ],
  "status": 0,
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null,
  "parameters": []
}
```

Response 200:

```json
"2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8"
```

## Data connections

Used by: BundleJs `<osos-data-sources>` · npm `DataSourceManagementPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listDataSourceTypes | `GET /data-sources/types` | `listDataSourceTypes` |
| listDataSources | `GET /data-sources` | `listDataSources` |
| getDataSource | `GET /data-sources/{id}` | `getDataSource` |
| createDataSource | `POST /data-sources` | `createDataSource` |
| updateDataSource | `PUT /data-sources/{id}` | `updateDataSource` |
| deleteDataSource | `DELETE /data-sources/{id}` | `deleteDataSource` |
| testDataSourceSettings | `POST /data-sources/test` | `testDataSourceSettings` |
| testDataSource | `POST /data-sources/{id}/test` | `testDataSource` |
| listDataSourceObjects | `GET /data-sources/{id}/objects` | `listDataSourceObjects` |
| listDataSourceColumns | `GET /data-sources/{id}/columns` | `listDataSourceColumns` |
| listDataSourceRelationships | `GET /data-sources/{id}/relationships` | `listDataSourceRelationships` |
| previewDataSourceObject | `POST /data-sources/{id}/preview` | `previewDataSourceObject` |
| getDataSourcePermissions | `GET /data-sources/{id}/permissions` | `getDataSourcePermissions` |
| saveDataSourcePermissions | `PUT /data-sources/{id}/permissions` | `saveDataSourcePermissions` |

### listDataSourceTypes · `GET /data-sources/types`

Response 200:

```json
[{"type":0,"name":"PostgreSQL","category":"Database","available":true,"defaultPort":5432}]
```

### listDataSources · `GET /data-sources`

Response 200:

```json
[
  {
    "id": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
    "name": "Sales DB",
    "type": 0,
    "host": "db.acme.local",
    "database": "sales",
    "status": 1,
    "lastTestedAt": "2026-11-19T08:00:00+00:00",
    "usageCount": 1,
    "isOwner": true
  }
]
```

### getDataSource · `GET /data-sources/{id}`

Response 200:

```json
{
  "id": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000,
  "hasPassword": true,
  "status": 1,
  "lastTestedAt": "2026-11-19T08:00:00+00:00",
  "lastTestMessage": "Connected",
  "serverVersion": "PostgreSQL 16.2",
  "usageCount": 1,
  "isOwner": true
}
```

### createDataSource · `POST /data-sources`

Request body:

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": "s3cret",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response 200:

```json
"6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6"
```

### updateDataSource · `PUT /data-sources/{id}`

Request body:

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": null,
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response 200:

```json
"6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6"
```

### deleteDataSource · `DELETE /data-sources/{id}`

Response 204: empty body.

### testDataSourceSettings · `POST /data-sources/test`

Request body:

```json
{
  "name": "Sales DB",
  "type": 0,
  "host": "db.acme.local",
  "port": 5432,
  "database": "sales",
  "username": "report_reader",
  "password": "s3cret",
  "sslMode": 0,
  "commandTimeoutSeconds": 300,
  "rowLimit": 100000
}
```

Response 200:

```json
{"success":true,"message":"Connected","serverVersion":"PostgreSQL 16.2","elapsedMs":120}
```

### testDataSource · `POST /data-sources/{id}/test`

Response 200:

```json
{"success":true,"message":"Connected","serverVersion":"PostgreSQL 16.2","elapsedMs":98}
```

### listDataSourceObjects · `GET /data-sources/{id}/objects`

Response 200:

```json
[{"schema":"public","name":"orders","kind":"Table"}]
```

### listDataSourceColumns · `GET /data-sources/{id}/columns`

Query: `schema`, `name` (required).

Response 200:

```json
[{"name":"amount","dataType":"numeric","isPrimaryKey":false,"isNullable":true}]
```

### listDataSourceRelationships · `GET /data-sources/{id}/relationships`

Response 200:

```json
[
  {
    "fromSchema": "public",
    "fromTable": "orders",
    "fromColumn": "customer_id",
    "toSchema": "public",
    "toTable": "customers",
    "toColumn": "id"
  }
]
```

### previewDataSourceObject · `POST /data-sources/{id}/preview`

Request body:

```json
{"schema":"public","name":"orders"}
```

Response 200:

```json
{"columns":[{"name":"amount","dataType":"numeric"}],"rows":[{"amount":120.5}]}
```

### getDataSourcePermissions · `GET /data-sources/{id}/permissions`

Response 200:

```json
[{"principalType":1,"principalId":"SALES_MANAGER"}]
```

### saveDataSourcePermissions · `PUT /data-sources/{id}/permissions`

Request body:

```json
[{"principalType":1,"principalId":"SALES_MANAGER"}]
```

Response 204: empty body.

## Filters (list + form)

Used by: Your list page · BundleJs `<osos-filter-form>` · npm `FilterFormPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listFilters | `GET /dashboard-filters` | `listFilters` |
| deleteFilter | `DELETE /dashboard-filters/{id}` | `deleteFilter` |
| getFilter | `GET /dashboard-filters/{id}` | `getFilter` |
| listDatasets | `GET /dashboard-datasets` | `listDatasets` |
| getDataset | `GET /dashboard-datasets/{id}` | `getDataset` |
| getDatasetDropdownOptions | `GET /dashboard-datasets/{id}/dropdown-options` | `getDatasetDropdownOptions` |
| createFilter | `POST /dashboard-filters` | `createFilter` |
| updateFilter | `PUT /dashboard-filters/{id}` | `updateFilter` |

### listFilters · `GET /dashboard-filters`

Query: `moduleScope`, `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
      "code": "REGION",
      "name": "Region",
      "displayName": "Region",
      "description": null,
      "moduleScope": "SALES",
      "valueType": 4,
      "filterBehavior": "multiselect",
      "defaultStringValue": null,
      "defaultNumberValue": null,
      "defaultBoolValue": null,
      "defaultDropdownValue": null,
      "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "dropdownSqlQuery": null,
      "dateDefaultMode": 0,
      "dateRelativePreset": null,
      "dateOffsetExpression": null,
      "dateCustomFrom": null,
      "dateCustomTo": null,
      "status": 0,
      "renderMode": null,
      "quickPresetsJson": null,
      "defaultPreset": null,
      "dateCustomFromAnchor": null,
      "dateCustomToAnchor": null,
      "dropdownValueField": "Region",
      "dropdownLabelField": "Region",
      "isActive": true,
      "isDeleted": false
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### deleteFilter · `DELETE /dashboard-filters/{id}`

Response 200:

```json
true
```

### getFilter · `GET /dashboard-filters/{id}`

Response 200:

```json
{
  "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region",
  "isActive": true,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b"
}
```

### listDatasets · `GET /dashboard-datasets`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getDataset · `GET /dashboard-datasets/{id}`

Response 200:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

### getDatasetDropdownOptions · `GET /dashboard-datasets/{id}/dropdown-options`

Query: `valueField`, `labelField`, `search`, `skip`, `take`, `values`.

Response 200:

```json
{"items":[{"value":"GCC","label":"GCC"}],"hasMore":false}
```

### createFilter · `POST /dashboard-filters`

Request body:

```json
{
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region"
}
```

Response 201:

```json
"4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
```

### updateFilter · `PUT /dashboard-filters/{id}`

Request body:

```json
{
  "id": "4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0",
  "code": "REGION",
  "name": "Region",
  "displayName": "Region",
  "description": null,
  "moduleScope": "SALES",
  "valueType": 4,
  "filterBehavior": "multiselect",
  "defaultStringValue": null,
  "defaultNumberValue": null,
  "defaultBoolValue": null,
  "defaultDropdownValue": null,
  "dropdownDatasetId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "dropdownSqlQuery": null,
  "dateDefaultMode": 0,
  "dateRelativePreset": null,
  "dateOffsetExpression": null,
  "dateCustomFrom": null,
  "dateCustomTo": null,
  "status": 0,
  "renderMode": null,
  "quickPresetsJson": null,
  "defaultPreset": null,
  "dateCustomFromAnchor": null,
  "dateCustomToAnchor": null,
  "dropdownValueField": "Region",
  "dropdownLabelField": "Region",
  "isActive": true
}
```

Response 200:

```json
"4c3d2e1f-0a9b-4c8d-a7e6-f5d4c3b2a1f0"
```

## Hierarchies (list + form)

Used by: Your list page · BundleJs `<osos-hierarchy-form>` · npm `HierarchyFormPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| listHierarchies | `GET /dashboard/semantic/hierarchies` | `listHierarchies` |
| deleteHierarchy | `DELETE /dashboard/semantic/hierarchies/{id}` | `deleteHierarchy` |
| getHierarchy | `GET /dashboard/semantic/hierarchies/{id}` | `getHierarchy` |
| listDatasets | `GET /dashboard-datasets` | `listDatasets` |
| getDataset | `GET /dashboard-datasets/{id}` | `getDataset` |
| validateDatasetHierarchyLink | `GET /dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}` | `validateDatasetHierarchyLink` |
| createHierarchy | `POST /dashboard/semantic/hierarchies` | `createHierarchy` |
| updateHierarchy | `PUT /dashboard/semantic/hierarchies/{id}` | `updateHierarchy` |

### listHierarchies · `GET /dashboard/semantic/hierarchies`

Query: `module`, `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
      "code": "HIER_LOCATION",
      "hierarchyName": "Location",
      "module": "GLOBAL",
      "isActive": true,
      "status": 0,
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "description": null
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### deleteHierarchy · `DELETE /dashboard/semantic/hierarchies/{id}`

Response 204: empty body.

### getHierarchy · `GET /dashboard/semantic/hierarchies/{id}`

Response 200:

```json
{
  "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "isActive": true,
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "levels": [{"level":1,"displayName":"Region","dimensionColumn":"Region","datasetParameter":null}],
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null
}
```

### listDatasets · `GET /dashboard-datasets`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getDataset · `GET /dashboard-datasets/{id}`

Response 200:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

### validateDatasetHierarchyLink · `GET /dashboard/semantic/dashboard-datasets/{datasetId}/validate/{hierarchyId}`

Response 200:

```json
{"isValid":true,"issues":[]}
```

### createHierarchy · `POST /dashboard/semantic/hierarchies`

Request body:

```json
{
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "levels": [
    {
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "datasetParameter": null,
      "parentLevel": null
    },
    {
      "level": 2,
      "displayName": "Country",
      "dimensionColumn": "Country",
      "datasetParameter": null,
      "parentLevel": 1
    }
  ],
  "status": 0,
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null
}
```

Response 201:

```json
"7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a"
```

### updateHierarchy · `PUT /dashboard/semantic/hierarchies/{id}`

Request body:

```json
{
  "id": "7d6c5b4a-3f2e-4d1c-b0a9-8f7e6d5c4b3a",
  "code": "HIER_LOCATION",
  "hierarchyName": "Location",
  "module": "GLOBAL",
  "levels": [
    {
      "level": 1,
      "displayName": "Region",
      "dimensionColumn": "Region",
      "datasetParameter": null,
      "parentLevel": null
    },
    {
      "level": 2,
      "displayName": "Country",
      "dimensionColumn": "Country",
      "datasetParameter": null,
      "parentLevel": 1
    }
  ],
  "status": 0,
  "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "description": null,
  "isActive": true
}
```

Response 200:

```json
true
```

## Access (roles and users)

Used by: BundleJs `<osos-access>` · npm `AccessPageComponent`.

| Call | Endpoint | Java / PHP method |
| --- | --- | --- |
| getPrincipalAccess | `GET /dashboard-access/{principalType}/{principalId}` | `getPrincipalAccess` |
| savePrincipalAccess | `PUT /dashboard-access/{principalType}/{principalId}` | `savePrincipalAccess` |
| listAllDashboards | `GET /dashboard/all` | `listAllDashboards` |
| getMyCapabilities | `GET /me/capabilities` | `getMyCapabilities` |
| listDatasets | `GET /dashboard-datasets` | `listDatasets` |
| getDataset | `GET /dashboard-datasets/{id}` | `getDataset` |

### getPrincipalAccess · `GET /dashboard-access/{principalType}/{principalId}`

Response 200:

```json
{
  "dashboards": [
    {
      "dashboardId": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "name": "Sales overview",
      "grant": "100000",
      "isOwner": true,
      "canGrant": true
    }
  ],
  "datasets": [
    {
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "name": "Sales orders",
      "level": 0,
      "rowRuleColumn": null,
      "rowRuleAttribute": null,
      "hiddenColumns": [],
      "canManage": true
    }
  ]
}
```

### savePrincipalAccess · `PUT /dashboard-access/{principalType}/{principalId}`

Request body:

```json
{
  "principalType": 1,
  "principalId": "SALES_MANAGER",
  "dashboards": [{"dashboardId":"9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5","grant":"100000"}],
  "datasets": [
    {
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "level": 0,
      "rowRuleColumn": null,
      "rowRuleAttribute": null,
      "hiddenColumns": []
    }
  ]
}
```

Response 200:

```json
true
```

### listAllDashboards · `GET /dashboard/all`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "9e8d7c6b-5a4f-4e3d-b2c1-a0f9e8d7c6b5",
      "code": "SALES_OVERVIEW",
      "moduleCode": "SALES",
      "name": "Sales overview",
      "description": "Monthly sales",
      "ownerId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
      "isShared": true,
      "isDefault": false,
      "tags": "sales",
      "status": 0,
      "publishState": 0,
      "currentVersion": 2,
      "publishedVersion": 2,
      "parentDashboardId": null,
      "canEdit": true,
      "canDelete": true,
      "canClone": true,
      "isOwner": true,
      "widgetCount": 1,
      "createdDate": "2026-11-19T08:00:00+00:00",
      "updatedDate": "2026-11-19T08:30:00+00:00"
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getMyCapabilities · `GET /me/capabilities`

Response 200:

```json
{
  "userId": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "callType": "External",
  "roles": ["SALES_MANAGER"],
  "capabilities": ["Viewer","Builder"]
}
```

### listDatasets · `GET /dashboard-datasets`

Query: `$top`, `$skip`.

Response 200:

```json
{
  "count": 1,
  "items": [
    {
      "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "code": "SALES_ORDERS",
      "name": "Sales orders",
      "moduleScope": "SALES",
      "dataSourceType": 1,
      "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
      "isActive": true,
      "status": 0,
      "fieldsCount": 3
    }
  ],
  "favoriteIds": [],
  "columns": null
}
```

### getDataset · `GET /dashboard-datasets/{id}`

Response 200:

```json
{
  "id": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
  "code": "SALES_ORDERS",
  "name": "Sales orders",
  "description": null,
  "moduleScope": "SALES",
  "dataSourceType": 1,
  "sourceDatasetId": null,
  "connectionString": null,
  "sqlQuery": "SELECT ...",
  "isActive": true,
  "fields": [
    {
      "id": "8a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
      "datasetDefinitionId": "2b7e4c1a-9d3f-4e6a-b1c2-d3e4f5a6b7c8",
      "fieldName": "Region",
      "displayName": "Region",
      "dataType": 0,
      "usageType": 1,
      "allowForXAxis": true,
      "allowForYAxis": false,
      "allowForZAxis": false,
      "allowedOperatorsJson": "[\"=\",\"!=\",\"in\"]",
      "description": null,
      "isCommonFilter": false,
      "commonFilterName": null,
      "filterBehavior": null,
      "dropdownDatasetId": null,
      "dropdownSqlQuery": null
    }
  ],
  "parameters": [],
  "status": 0,
  "createdDate": "2026-11-19T08:00:00+00:00",
  "createdBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "updatedDate": "2026-11-19T08:00:00+00:00",
  "updatedBy": "0f9e8d7c-6b5a-4493-8271-605f4e3d2c1b",
  "dbProvider": null,
  "dataSourceId": "6f1c2a7e-1b2c-4d5e-8f90-a1b2c3d4e5f6",
  "queryDesignJson": null
}
```

