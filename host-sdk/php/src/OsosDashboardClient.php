<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Enums\PrincipalType;
use Osos\DashboardHost\Exception\SeedImportException;
use Osos\DashboardHost\Exception\TransportException;
use Osos\DashboardHost\Http\HttpResponse;
use stdClass;

final class OsosDashboardClient
{
    public function __construct(
        private readonly DashboardConnection $connection,
        private readonly DashboardUser $user,
        private readonly ?string $defaultModule = null,
    ) {
    }

    public function user(): DashboardUser
    {
        return $this->user;
    }

    public function module(): ?string
    {
        return $this->defaultModule;
    }

    public function withModule(?string $moduleCode): self
    {
        return new self($this->connection, $this->user, $moduleCode === '' ? null : $moduleCode);
    }

    /**
     * @param array<string, mixed> $query
     *
     * @throws TransportException
     */
    public function send(string $method, string $path, mixed $body = null, ?string $moduleCode = null, array $query = []): DashboardResponse
    {
        return DashboardResponse::from($this->raw($method, $path, $body, $moduleCode, $query, 'application/json'));
    }

    /**
     * @param array<string, scalar|null> $parameters dataset parameter values baked into the token
     */
    public function requestToken(array $parameters = []): DashboardResponse
    {
        return DashboardResponse::from($this->connection->tokens()->issue($this->user, $parameters));
    }

    /**
     * @param list<array<string, mixed>> $tenants items of Requests\SeedImportRequest::tenant()
     *
     * @throws SeedImportException
     * @throws TransportException
     */
    public function importSeedPackage(SeedPackage|string $package, array $tenants): SeedImportResult
    {
        return $this->connection->importSeedPackage(
            $package instanceof SeedPackage ? $package : SeedPackage::fromFile($package),
            $tenants,
        );
    }

    public function getConfig(): DashboardResponse
    {
        return $this->send('GET', 'config');
    }

    public function getMyCapabilities(): DashboardResponse
    {
        return $this->send('GET', 'me/capabilities');
    }

    public function listModules(): DashboardResponse
    {
        return $this->send('GET', 'modules');
    }

    public function getModules(): DashboardResponse
    {
        return $this->listModules();
    }

    /**
     * @param list<array{code: string, name: string, isDefault?: ?bool, isActive?: ?bool, sortOrder?: ?int}> $modules
     */
    public function seedModules(array $modules): DashboardResponse
    {
        return $this->send('PUT', 'modules', array_values($modules));
    }

    public function listDataSourceTypes(?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'data-sources/types', null, $moduleCode);
    }

    public function listDataSources(?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'data-sources', null, $moduleCode);
    }

    public function getDataSource(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('data-sources/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataSource see Requests\DataSourceRequest::create()
     */
    public function createDataSource(array $dataSource, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'data-sources', $this->object($dataSource), $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataSource
     */
    public function updateDataSource(string $id, array $dataSource, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('data-sources/{}', $id), $this->object($dataSource), $moduleCode);
    }

    public function deleteDataSource(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('data-sources/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataSource
     */
    public function testDataSourceSettings(array $dataSource, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'data-sources/test', $this->object($dataSource), $moduleCode);
    }

    public function testDataSource(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-sources/{}/test', $id), null, $moduleCode);
    }

    public function listDataSourceObjects(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('data-sources/{}/objects', $id), null, $moduleCode);
    }

    public function listDataSourceColumns(string $id, string $name, ?string $schema = null, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('data-sources/{}/columns', $id), null, $moduleCode, ['schema' => $schema, 'name' => $name]);
    }

    public function listDataSourceRelationships(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('data-sources/{}/relationships', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $request
     */
    public function previewDataSourceObject(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-sources/{}/preview', $id), $this->object($request), $moduleCode);
    }

    public function getDataSourcePermissions(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('data-sources/{}/permissions', $id), null, $moduleCode);
    }

    /**
     * @param list<array{principalType: int, principalId: string}> $permissions
     */
    public function saveDataSourcePermissions(string $id, array $permissions, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('data-sources/{}/permissions', $id), array_values($permissions), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request
     */
    public function renderQueryDesign(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-source-queries/{}/design/render', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request
     */
    public function validateQueryFormula(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-source-queries/{}/design/validate-formula', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request see Requests\DataSourceRequest::query()
     */
    public function previewDataSourceQuery(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-source-queries/{}/preview', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request see Requests\DataSourceRequest::query()
     */
    public function describeDataSourceQuery(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('data-source-queries/{}/describe', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $query extra OData options ($jsonFilter, ...); they win over the positional values
     */
    public function listDatasets(int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard-datasets', null, $moduleCode, $this->odata([], $top, $skip, $filter, $orderBy, $query));
    }

    public function getDataset(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-datasets/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataset
     */
    public function createDataset(array $dataset, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard-datasets', $this->object($dataset), $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataset
     */
    public function updateDataset(string $id, array $dataset, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-datasets/{}', $id), $this->object($dataset), $moduleCode);
    }

    public function deleteDataset(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard-datasets/{}', $id), null, $moduleCode);
    }

    public function detectDatasetFields(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-datasets/{}/detect-fields', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $field see Requests\DatasetRequest::fieldDefinition() (integer enums)
     */
    public function addDatasetField(string $id, array $field, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard-datasets/{}/fields', $id), $this->object($field), $moduleCode);
    }

    /**
     * @param array<string, mixed> $field see Requests\DatasetRequest::fieldDefinition() (integer enums)
     */
    public function updateDatasetField(string $fieldId, array $field, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-datasets/fields/{}', $fieldId), $this->object($field), $moduleCode);
    }

    public function deleteDatasetField(string $fieldId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard-datasets/fields/{}', $fieldId), null, $moduleCode);
    }

    /**
     * @param list<array<string, mixed>> $parameters see Requests\DatasetRequest::parameter()
     */
    public function saveDatasetParameters(string $id, array $parameters, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-datasets/{}/parameters', $id), array_values($parameters), $moduleCode);
    }

    /**
     * @param array<string, mixed> $query valueField, labelField
     */
    public function getDatasetDropdownValues(string $id, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-datasets/{}/dropdown-values', $id), null, $moduleCode, $query);
    }

    /**
     * @param array<string, mixed> $query valueField, labelField, search, skip, take, values (list)
     */
    public function getDatasetDropdownOptions(string $id, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-datasets/{}/dropdown-options', $id), null, $moduleCode, $query);
    }

    /**
     * @param array<string, mixed> $dataset see Requests\DatasetRequest::save() (string field types)
     */
    public function saveNewDataset(array $dataset, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard-datasets/save', $this->object($dataset), $moduleCode);
    }

    /**
     * @param array<string, mixed> $dataset see Requests\DatasetRequest::save() with id set
     */
    public function saveExistingDataset(array $dataset, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', 'dashboard-datasets/save', $this->object($dataset), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request see Requests\DatasetRequest::previewAs()
     */
    public function previewDatasetAs(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard-datasets/{}/preview-as', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $query extra OData options; they win over the positional values
     */
    public function listFilters(?string $moduleScope = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard-filters', null, $moduleCode, $this->odata(['moduleScope' => $moduleScope], $top, $skip, $filter, $orderBy, $query));
    }

    public function getFilter(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-filters/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $filter see Requests\FilterRequest
     */
    public function createFilter(array $filter, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard-filters', $this->object($filter), $moduleCode);
    }

    /**
     * @param array<string, mixed> $filter see Requests\FilterRequest
     */
    public function updateFilter(string $id, array $filter, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-filters/{}', $id), $this->object($filter), $moduleCode);
    }

    public function deleteFilter(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard-filters/{}', $id), null, $moduleCode);
    }

    public function getFilterDropdownValues(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-filters/{}/dropdown-values', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $query search, skip, take, values (list)
     */
    public function getFilterDropdownOptions(string $id, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-filters/{}/dropdown-options', $id), null, $moduleCode, $query);
    }

    /**
     * @param array<string, mixed> $query extra OData options; they win over the positional values
     */
    public function listHierarchies(?string $module = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/semantic/hierarchies', null, $moduleCode, $this->odata(['module' => $module], $top, $skip, $filter, $orderBy, $query));
    }

    /**
     * @param array<string, mixed> $query module
     */
    public function listActiveHierarchies(array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/semantic/hierarchies/active', null, $moduleCode, $query);
    }

    public function getHierarchy(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/semantic/hierarchies/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $hierarchy
     */
    public function createHierarchy(array $hierarchy, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/semantic/hierarchies', $this->object($hierarchy), $moduleCode);
    }

    /**
     * @param array<string, mixed> $hierarchy
     */
    public function updateHierarchy(string $id, array $hierarchy, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/semantic/hierarchies/{}', $id), $this->object($hierarchy), $moduleCode);
    }

    public function deleteHierarchy(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/semantic/hierarchies/{}', $id), null, $moduleCode);
    }

    public function getDatasetHierarchyLinkMap(string $datasetId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/semantic/dashboard-datasets/{}/linkmap', $datasetId), null, $moduleCode);
    }

    public function validateDatasetHierarchyLink(string $datasetId, string $hierarchyId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/semantic/dashboard-datasets/{}/validate/{}', $datasetId, $hierarchyId), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $link
     */
    public function linkHierarchyToDataset(string $datasetId, array $link, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard/semantic/dashboard-datasets/{}/hierarchylinks', $datasetId), $this->object($link), $moduleCode);
    }

    /**
     * @param array<string, string|null> $aliases plain JSON object, no wrapper
     */
    public function saveHierarchyLinkAliases(string $id, array $aliases, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/semantic/hierarchylinks/{}/aliases', $id), $this->object($aliases), $moduleCode);
    }

    public function unlinkHierarchy(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/semantic/hierarchylinks/{}', $id), null, $moduleCode);
    }

    public function listDrillPaths(string $dashboardId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/drillpaths', null, $moduleCode, ['dashboardId' => $dashboardId]);
    }

    /**
     * @param array{dashboardId: string, name: string, levelsJson: string} $drillPath
     */
    public function createDrillPath(array $drillPath, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/drillpaths', $this->object($drillPath), $moduleCode);
    }

    /**
     * @param array<string, mixed> $drillPath
     */
    public function updateDrillPath(string $id, array $drillPath, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/drillpaths/{}', $id), $this->object($drillPath), $moduleCode);
    }

    public function deleteDrillPath(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/drillpaths/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $query moduleCode
     */
    public function listMetrics(array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/metrics', null, $moduleCode, $query);
    }

    public function getMetric(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/metrics/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $metric the metric DTO; sent wrapped as {"metric": ...}
     */
    public function createMetric(array $metric, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/metrics', $this->wrap('metric', $metric), $moduleCode);
    }

    /**
     * @param array<string, mixed> $metric the metric DTO; sent wrapped as {"metric": ...}
     */
    public function updateMetric(string $id, array $metric, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/metrics/{}', $id), $this->wrap('metric', $metric), $moduleCode);
    }

    public function deleteMetric(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/metrics/{}', $id), null, $moduleCode);
    }

    public function getDashboard(string $id, bool $editMode = false, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/{}', $id), null, $moduleCode, ['editMode' => $editMode]);
    }

    /**
     * @param array<string, mixed> $dashboard see Requests\DashboardRequest::create()
     */
    public function createDashboard(array $dashboard, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard', $this->object($dashboard), $moduleCode ?? $this->bodyModule($dashboard));
    }

    /**
     * @param array<string, mixed> $dashboard see Requests\DashboardRequest::update()
     */
    public function updateDashboard(string $id, array $dashboard, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/{}', $id), $this->object($dashboard), $moduleCode ?? $this->bodyModule($dashboard));
    }

    public function deleteDashboard(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $request see Requests\DashboardRequest::clone()
     */
    public function cloneDashboard(array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/child', $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $layout see Requests\DashboardRequest::layout()
     */
    public function saveDashboardLayout(string $id, array $layout, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/{}/layout', $id), ['dashboardId' => $id] + $layout, $moduleCode);
    }

    /**
     * @param array<string, mixed> $dashboard header, widgets, layout and assigned filters in one transaction
     */
    public function saveDashboard(string $id, array $dashboard, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/{}/save', $id), $this->object($dashboard), $moduleCode);
    }

    /**
     * @param array<string, mixed>|list<array<string, mixed>> $shares {"shares": [...]} or the bare list of entries (Requests\ShareRequest)
     */
    public function shareDashboard(string $id, array $shares, ?string $moduleCode = null): DashboardResponse
    {
        $body = array_is_list($shares) ? ['shares' => $shares] : $shares;

        return $this->call('POST', $this->path('dashboard/{}/share', $id), ['dashboardId' => $id] + $body, $moduleCode);
    }

    /**
     * @param array{principalType: int|PrincipalType, principalId: string} $principal sent as the DELETE body (Requests\ShareRequest::unshare())
     */
    public function unshareDashboard(string $id, array $principal, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/{}/share', $id), ['dashboardId' => $id] + $principal, $moduleCode);
    }

    public function getDashboardPermissions(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/{}/permissions', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $query excludeId
     */
    public function checkDashboardNameExists(string $name, array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/validator/name/{}', $name), null, $moduleCode, $query);
    }

    /**
     * @param array<string, mixed> $request
     */
    public function getRequiredDatasets(array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/required-datasets', $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed>|string $publish {"changeNote": ...} or the change note
     */
    public function publishDashboard(string $id, array|string $publish, ?string $moduleCode = null): DashboardResponse
    {
        $body = is_string($publish) ? ['changeNote' => $publish] : $publish;

        return $this->call('POST', $this->path('dashboard/{}/publish', $id), ['dashboardId' => $id] + $body, $moduleCode);
    }

    /**
     * @param array<string, mixed>|int $rollback {"targetVersionNumber": n} or the version number
     */
    public function rollbackDashboard(string $id, array|int $rollback, ?string $moduleCode = null): DashboardResponse
    {
        $body = is_int($rollback) ? ['targetVersionNumber' => $rollback] : $rollback;

        return $this->call('POST', $this->path('dashboard/{}/rollback', $id), ['dashboardId' => $id] + $body, $moduleCode);
    }

    public function listDashboardVersions(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/{}/versions', $id), null, $moduleCode);
    }

    public function compareDashboardVersions(string $id, int $a, int $b, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/{}/versions/compare', $id), null, $moduleCode, ['a' => $a, 'b' => $b]);
    }

    public function getAssignedFilters(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/{}/assigned-filters', $id), null, $moduleCode);
    }

    /**
     * @param list<array<string, mixed>> $filters see Requests\DashboardRequest::assignedFilter()
     */
    public function saveAssignedFilters(string $id, array $filters, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/{}/assigned-filters', $id), array_values($filters), $moduleCode);
    }

    public function listChartTemplates(?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/charttemplates', null, $moduleCode);
    }

    /**
     * @param list<array<string, mixed>> $items see Requests\WidgetRequest::batchItem()
     */
    public function getWidgetDataBatch(array $items, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/widgets/data', array_values($items), $moduleCode);
    }

    /**
     * @param array<string, mixed> $widget the widget DTO (Requests\WidgetRequest); sent wrapped as {"widget": ...}
     */
    public function addWidget(array $widget, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', 'dashboard/widgets', $this->wrap('widget', $widget), $moduleCode);
    }

    /**
     * @param array<string, mixed> $widget the widget DTO; sent wrapped as {"widget": ...}
     */
    public function updateWidget(string $id, array $widget, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard/widgets/{}', $id), $this->wrap('widget', $widget), $moduleCode);
    }

    public function deleteWidget(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/widgets/{}', $id), null, $moduleCode);
    }

    /**
     * @param array<string, mixed>|null $request see Requests\WidgetRequest::data()
     */
    public function getWidgetData(string $id, ?array $request = null, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard/widgets/{}/data', $id), $this->object($request ?? []), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request {clickedValue, drillStack, page, pageSize}
     */
    public function drillDownWidget(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard/widgets/{}/drilldown', $id), $this->object($request), $moduleCode);
    }

    public function getWidgetDrillableFields(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/widgets/{}/drillable-fields', $id), null, $moduleCode);
    }

    public function getWidgetHierarchyFieldMap(string $id, string $hierarchyId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/widgets/{}/hierarchies/{}/field-map', $id, $hierarchyId), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $request
     */
    public function crossDrillDownWidget(string $id, array $request, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard/widgets/{}/crossdrilldown', $id), $this->object($request), $moduleCode);
    }

    /**
     * @param array<string, mixed> $request see Requests\ExportRequest (empty = server defaults)
     */
    public function createExport(string $id, array $request = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('POST', $this->path('dashboard/{}/exports', $id), $this->object($request), $moduleCode);
    }

    public function listMyExports(?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/exports', null, $moduleCode);
    }

    public function getExport(string $jobId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard/exports/{}', $jobId), null, $moduleCode);
    }

    public function downloadExport(string $jobId, ?string $moduleCode = null): DashboardFile
    {
        return DashboardFile::from($this->raw('GET', $this->path('dashboard/exports/{}/download', $jobId), null, $moduleCode ?? $this->defaultModule, [], '*/*'));
    }

    public function dismissExport(string $jobId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('DELETE', $this->path('dashboard/exports/{}', $jobId), null, $moduleCode);
    }

    public function getPrincipalAccess(PrincipalType|string $principalType, string $principalId, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-access/{}/{}', $this->principalType($principalType), $principalId), null, $moduleCode);
    }

    /**
     * @param array<string, mixed> $access see Requests\AccessRequest::principal(); REPLACES all grants of the principal
     */
    public function savePrincipalAccess(PrincipalType|string $principalType, string $principalId, array $access, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-access/{}/{}', $this->principalType($principalType), $principalId), $this->object($access), $moduleCode);
    }

    public function getDatasetAccess(string $id, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', $this->path('dashboard-datasets/{}/access', $id), null, $moduleCode);
    }

    /**
     * @param list<array<string, mixed>> $grants see Requests\AccessRequest::datasetGrant(); REPLACES every grant of the dataset
     */
    public function saveDatasetAccess(string $id, array $grants, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('PUT', $this->path('dashboard-datasets/{}/access', $id), array_values($grants), $moduleCode);
    }

    /**
     * $moduleCode is sent as the query value and as X-Dashboard-Module.
     *
     * @param array<string, mixed> $query extra OData options; they win over the positional values
     */
    public function listPublishedDashboards(?string $moduleCode = null, int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, array $query = []): DashboardResponse
    {
        return $this->call('GET', 'dashboard', null, $moduleCode, $this->odata(['moduleCode' => $moduleCode], $top, $skip, $filter, $orderBy, $query));
    }

    /**
     * $moduleCode is sent as the query value and as X-Dashboard-Module.
     *
     * @param array<string, mixed> $query OData options ($top, $skip, $orderby, $filter, $jsonFilter)
     */
    public function getInsightHub(string $moduleCode, array $query = []): DashboardResponse
    {
        return $this->call('GET', 'dashboard/hub', null, $moduleCode, $this->odata(['moduleCode' => $moduleCode], 50, 0, null, null, $query));
    }

    public function listHubDashboards(string $moduleCode, int $top = 200, int $skip = 0): DashboardResponse
    {
        return $this->getInsightHub($moduleCode, ['$top' => max(1, $top), '$skip' => max(0, $skip)]);
    }

    /**
     * @param array<string, mixed> $query OData options ($top, $skip, $orderby, $filter, $jsonFilter)
     */
    public function listAllDashboards(array $query = [], ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/all', null, $moduleCode, $this->odata([], 50, 0, null, null, $query));
    }

    public function listDashboards(int $top = 50, int $skip = 0, ?string $filter = null, ?string $orderBy = null, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/all', null, $moduleCode, $this->odata([], $top, $skip, $filter, $orderBy, []));
    }

    public function listActiveDashboards(?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/active', null, $moduleCode);
    }

    /**
     * @param list<string> $ids
     */
    public function getDashboardsByIds(array $ids, ?string $moduleCode = null): DashboardResponse
    {
        return $this->call('GET', 'dashboard/ids', null, $moduleCode, ['id' => array_values($ids)]);
    }

    /**
     * @param array<string, mixed> $query
     */
    private function call(string $method, string $path, mixed $body = null, ?string $moduleCode = null, array $query = []): DashboardResponse
    {
        return $this->send($method, $path, $body, $moduleCode ?? $this->defaultModule, $query);
    }

    /**
     * @param array<string, mixed> $query
     */
    private function raw(string $method, string $path, mixed $body, ?string $moduleCode, array $query, string $accept): HttpResponse
    {
        $headers = ['Accept' => $accept];
        if ($moduleCode !== null && $moduleCode !== '') {
            $headers['X-Dashboard-Module'] = $moduleCode;
        }

        $payload = null;
        if ($body !== null) {
            $payload = json_encode($body, JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
            $headers['Content-Type'] = 'application/json';
        }

        return $this->connection->send(
            $this->user,
            strtoupper($method),
            $path,
            DashboardConnection::buildQuery($query),
            $payload,
            $headers,
        );
    }

    private function path(string $template, string ...$params): string
    {
        $parts = explode('{}', $template);
        $path = array_shift($parts);
        foreach ($parts as $index => $part) {
            $path .= rawurlencode($params[$index]) . $part;
        }

        return $path;
    }

    private function principalType(PrincipalType|string $type): string
    {
        if ($type instanceof PrincipalType) {
            return $type->name;
        }

        return match (strtolower($type)) {
            'user', '0' => PrincipalType::User->name,
            'role', '1' => PrincipalType::Role->name,
            default => $type,
        };
    }

    /**
     * @param array<string, mixed> $body
     *
     * @return array<string, mixed>|stdClass
     */
    private function object(array $body): array|stdClass
    {
        return $body === [] ? new stdClass() : $body;
    }

    /**
     * @param array<string, mixed> $body
     *
     * @return array<string, mixed>
     */
    private function wrap(string $key, array $body): array
    {
        return count($body) === 1 && isset($body[$key]) && is_array($body[$key]) ? $body : [$key => $body];
    }

    /**
     * @param array<string, mixed> $body
     */
    private function bodyModule(array $body): ?string
    {
        $module = $body['moduleCode'] ?? null;

        return is_string($module) && $module !== '' && strcasecmp($module, 'GLOBAL') !== 0 ? $module : null;
    }

    /**
     * @param array<string, mixed> $leading
     * @param array<string, mixed> $query
     *
     * @return array<string, mixed>
     */
    private function odata(array $leading, int $top, int $skip, ?string $filter, ?string $orderBy, array $query): array
    {
        return array_replace($leading + [
            '$top' => max(1, $top),
            '$skip' => max(0, $skip),
            '$count' => true,
            '$filter' => $filter,
            '$orderby' => $orderBy,
        ], $query);
    }
}
