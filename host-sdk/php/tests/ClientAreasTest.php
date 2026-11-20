<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use Osos\DashboardHost\Enums\ConnectorType;
use Osos\DashboardHost\Enums\DashboardGrant;
use Osos\DashboardHost\Enums\DatasetAccessLevel;
use Osos\DashboardHost\Enums\FieldDataType;
use Osos\DashboardHost\Enums\FieldUsageType;
use Osos\DashboardHost\Enums\MetricFormat;
use Osos\DashboardHost\Enums\PrincipalType;
use Osos\DashboardHost\OsosDashboardClient;
use Osos\DashboardHost\Requests\AccessRequest;
use Osos\DashboardHost\Requests\DashboardRequest;
use Osos\DashboardHost\Requests\DataSourceRequest;
use Osos\DashboardHost\Requests\DatasetRequest;
use Osos\DashboardHost\Requests\ExportRequest;
use Osos\DashboardHost\Requests\FilterRequest;
use Osos\DashboardHost\Requests\ShareRequest;
use Osos\DashboardHost\Requests\WidgetRequest;

final class ClientAreasTest extends TestCase
{
    private function client(?string $module = null): OsosDashboardClient
    {
        return $this->connection()->client($this->user(), $module);
    }

    /**
     * @return array{method: string, path: string, query: string, headers: array<string, string>, body: mixed}
     */
    private function last(): array
    {
        $requests = $this->server->requests();
        $request = end($requests);
        [$path, $query] = array_pad(explode('?', $request['uri'], 2), 2, '');

        return [
            'method' => $request['method'],
            'path' => substr($path, strlen('/api/v1/embed')),
            'query' => $query,
            'headers' => $request['headers'],
            'body' => $request['body'] === '' ? null : json_decode($request['body'], true),
        ];
    }

    public function test_config_session_token_and_capabilities(): void
    {
        $client = $this->client('SALES');

        $token = $client->requestToken(['companyId' => '7']);
        self::assertSame(200, $token->status);
        self::assertSame('tok-1', $token->data['token']);
        $sent = $this->last();
        self::assertSame('/token', $sent['path']);
        self::assertSame(['companyId' => '7'], $sent['body']['parameters']);
        self::assertArrayNotHasKey('authorization', $sent['headers']);

        $client->getMyCapabilities();
        $sent = $this->last();
        self::assertSame(['GET', '/me/capabilities'], [$sent['method'], $sent['path']]);
        self::assertArrayNotHasKey('x-dashboard-module', $sent['headers']);
    }

    public function test_modules_seed_sends_a_json_array_without_module_header(): void
    {
        $this->client('SALES')->seedModules([['code' => 'SALES', 'name' => 'Sales', 'isDefault' => true]]);

        $sent = $this->last();
        self::assertSame(['PUT', '/modules'], [$sent['method'], $sent['path']]);
        self::assertSame([['code' => 'SALES', 'name' => 'Sales', 'isDefault' => true]], $sent['body']);
        self::assertArrayNotHasKey('x-dashboard-module', $sent['headers']);
    }

    public function test_data_sources_create_with_integer_enums_and_required_column_query(): void
    {
        $client = $this->client();

        $client->createDataSource(DataSourceRequest::create('Sales DB', ConnectorType::PostgreSql, 'db', 5432, 'sales', 'reader', 'pw'), 'SALES');
        $sent = $this->last();
        self::assertSame(['POST', '/data-sources'], [$sent['method'], $sent['path']]);
        self::assertSame(0, $sent['body']['type']);
        self::assertSame(0, $sent['body']['sslMode']);
        self::assertSame('SALES', $sent['headers']['x-dashboard-module']);

        $client->testDataSource('ds 1');
        $sent = $this->last();
        self::assertSame(['POST', '/data-sources/ds%201/test', null], [$sent['method'], $sent['path'], $sent['body']]);

        $client->listDataSourceColumns('ds1', 'orders', 'public');
        self::assertSame('schema=public&name=orders', $this->last()['query']);

        $client->previewDataSourceQuery('ds1', DataSourceRequest::query('SELECT 1'));
        self::assertSame(['sqlQuery' => 'SELECT 1', 'design' => null, 'parameters' => []], $this->last()['body']);
    }

    public function test_datasets_save_uses_string_field_types_and_add_field_uses_integers(): void
    {
        $client = $this->client();

        $client->saveNewDataset(DatasetRequest::save('C1', 'Orders', 'ds1', 'SELECT 1 AS "A"', [
            DatasetRequest::field('A', FieldDataType::Number, FieldUsageType::Metric),
        ]));
        $sent = $this->last();
        self::assertSame(['POST', '/dashboard-datasets/save'], [$sent['method'], $sent['path']]);
        self::assertSame(1, $sent['body']['dataSourceType']);
        self::assertSame('Number', $sent['body']['fields'][0]['dataType']);
        self::assertSame('Metric', $sent['body']['fields'][0]['usageType']);

        $client->addDatasetField('d1', DatasetRequest::fieldDefinition('B', FieldDataType::String, FieldUsageType::Dimension));
        $sent = $this->last();
        self::assertSame(0, $sent['body']['dataType']);
        self::assertSame(1, $sent['body']['usageType']);
        self::assertSame('["=","!=","in"]', $sent['body']['allowedOperatorsJson']);

        $client->getDatasetDropdownOptions('d1', ['valueField' => 'A', 'values' => ['x', 'y'], 'take' => 20]);
        self::assertSame('valueField=A&values=x&values=y&take=20', $this->last()['query']);

        $client->listDatasets(query: ['$top' => 5, '$jsonFilter' => '{}']);
        self::assertSame('$top=5&$skip=0&$count=true&$jsonFilter=%7B%7D', $this->last()['query']);
    }

    public function test_filters_create_dropdown_filter(): void
    {
        $this->client()->createFilter(FilterRequest::dropdown('REGION', 'Region', 'd1', 'Region'));

        $sent = $this->last();
        self::assertSame(['POST', '/dashboard-filters'], [$sent['method'], $sent['path']]);
        self::assertSame(4, $sent['body']['valueType']);
        self::assertSame(0, $sent['body']['dateDefaultMode']);
        self::assertSame('d1', $sent['body']['dropdownDatasetId']);
        self::assertSame('Region', $sent['body']['dropdownLabelField']);
        self::assertSame('multiselect', $sent['body']['filterBehavior']);
    }

    public function test_hierarchies_alias_map_is_a_plain_object(): void
    {
        $client = $this->client();

        $client->saveHierarchyLinkAliases('l1', []);
        $sent = $this->last();
        self::assertSame(['PUT', '/dashboard/semantic/hierarchylinks/l1/aliases'], [$sent['method'], $sent['path']]);
        self::assertSame('{}', $this->server->requests()[count($this->server->requests()) - 1]['body']);

        $client->listHierarchies('GLOBAL', 10);
        self::assertSame('module=GLOBAL&$top=10&$skip=0&$count=true', $this->last()['query']);
    }

    public function test_drill_paths_require_dashboard_id_query(): void
    {
        $this->client()->listDrillPaths('dash-1');

        $sent = $this->last();
        self::assertSame(['GET', '/dashboard/drillpaths', 'dashboardId=dash-1'], [$sent['method'], $sent['path'], $sent['query']]);
    }

    public function test_metrics_body_is_wrapped_once(): void
    {
        $client = $this->client();
        $metric = ['code' => 'TOTAL', 'format' => MetricFormat::Currency, 'queryId' => '00000000-0000-0000-0000-000000000000'];

        $client->createMetric($metric);
        $sent = $this->last();
        self::assertSame(['POST', '/dashboard/metrics'], [$sent['method'], $sent['path']]);
        self::assertSame(['metric' => ['code' => 'TOTAL', 'format' => 1, 'queryId' => '00000000-0000-0000-0000-000000000000']], $sent['body']);

        $client->updateMetric('m1', ['metric' => $metric]);
        self::assertSame(['metric' => ['code' => 'TOTAL', 'format' => 1, 'queryId' => '00000000-0000-0000-0000-000000000000']], $this->last()['body']);
    }

    public function test_dashboards_publish_share_and_delete_with_body(): void
    {
        $client = $this->client('SALES');

        $client->createDashboard(DashboardRequest::create('D1', 'Dash', 'GLOBAL'));
        self::assertSame('SALES', $this->last()['headers']['x-dashboard-module']);

        $client->getDashboard('d1');
        self::assertSame('editMode=false', $this->last()['query']);

        $client->publishDashboard('d1', 'First release');
        $sent = $this->last();
        self::assertSame(['POST', '/dashboard/d1/publish'], [$sent['method'], $sent['path']]);
        self::assertSame(['dashboardId' => 'd1', 'changeNote' => 'First release'], $sent['body']);

        $client->shareDashboard('d1', [ShareRequest::role('Sales'), ShareRequest::user('u-42', DashboardGrant::VIEW_EXPORT)]);
        self::assertSame([
            'dashboardId' => 'd1',
            'shares' => [
                ['principalType' => 1, 'principalId' => 'Sales', 'grant' => '100000'],
                ['principalType' => 0, 'principalId' => 'u-42', 'grant' => '100010'],
            ],
        ], $this->last()['body']);

        $client->unshareDashboard('d1', ShareRequest::unshare(PrincipalType::Role, 'Sales'));
        $sent = $this->last();
        self::assertSame(['DELETE', '/dashboard/d1/share'], [$sent['method'], $sent['path']]);
        self::assertSame(['dashboardId' => 'd1', 'principalType' => 1, 'principalId' => 'Sales'], $sent['body']);
        self::assertSame('application/json', $sent['headers']['content-type']);

        $client->compareDashboardVersions('d1', 1, 2);
        self::assertSame('a=1&b=2', $this->last()['query']);

        $client->saveDashboardLayout('d1', DashboardRequest::layout([DashboardRequest::cell('w1')], 3));
        $body = $this->last()['body'];
        self::assertSame('d1', $body['dashboardId']);
        self::assertSame('[{"widgetId":"w1","x":0,"y":0,"cols":6,"rows":4}]', $body['layoutData']);
        self::assertSame(3, $body['version']);
    }

    public function test_widgets_add_is_wrapped_and_data_body_defaults_to_object(): void
    {
        $client = $this->client();

        $client->addWidget(WidgetRequest::raw('d1', 'Sales by region', 'BAR_VERTICAL', 'ds1', WidgetRequest::config('Region', 'Amount'), 10));
        $sent = $this->last();
        self::assertSame(['POST', '/dashboard/widgets'], [$sent['method'], $sent['path']]);
        self::assertSame(['widget'], array_keys($sent['body']));
        self::assertSame(0, $sent['body']['widget']['widgetMode']);
        self::assertSame('ds1', $sent['body']['widget']['datasetDefinitionId']);
        self::assertSame('Region', json_decode($sent['body']['widget']['widgetConfigJson'], true)['groupByField']);

        $client->getWidgetData('w1');
        $requests = $this->server->requests();
        self::assertSame('{}', end($requests)['body']);

        $client->getWidgetDataBatch([WidgetRequest::batchItem('w1', [WidgetRequest::filter('Region', 'in', 'GCC,EU')])]);
        self::assertSame('in', $this->last()['body'][0]['runtimeFilters'][0]['operator']);
    }

    public function test_export_download_returns_bytes_type_and_file_name(): void
    {
        $client = $this->client();

        $client->createExport('d1', ExportRequest::pdf());
        $sent = $this->last();
        self::assertSame(['POST', '/dashboard/d1/exports'], [$sent['method'], $sent['path']]);
        self::assertSame(1, $sent['body']['format']);
        self::assertTrue($sent['body']['fullDashboard']);

        $file = $client->downloadExport('job-1');
        self::assertTrue($file->ok());
        self::assertSame("PK\x03\x04\x00\xFF\x00binary", $file->body);
        self::assertSame('application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', $file->contentType);
        self::assertSame('sales.xlsx', $file->fileName);

        $client->dismissExport('job-1');
        self::assertSame(['DELETE', '/dashboard/exports/job-1'], [$this->last()['method'], $this->last()['path']]);
    }

    public function test_access_role_and_user_grants(): void
    {
        $client = $this->client();

        $client->savePrincipalAccess(PrincipalType::Role, 'Sales', AccessRequest::principal(
            [AccessRequest::dashboard('d1')],
            [AccessRequest::dataset('ds1')],
        ));
        $sent = $this->last();
        self::assertSame(['PUT', '/dashboard-access/Role/Sales'], [$sent['method'], $sent['path']]);
        self::assertSame([
            'dashboards' => [['dashboardId' => 'd1', 'grant' => '100000']],
            'datasets' => [['datasetDefinitionId' => 'ds1', 'level' => 0, 'rowRuleColumn' => null, 'rowRuleAttribute' => null, 'hiddenColumns' => []]],
        ], $sent['body']);

        $client->getPrincipalAccess('user', 'u-alice');
        self::assertSame('/dashboard-access/User/u-alice', $this->last()['path']);

        $client->saveDatasetAccess('ds1', [AccessRequest::datasetGrant(PrincipalType::User, 'u-alice', DatasetAccessLevel::Use)]);
        $sent = $this->last();
        self::assertSame(['PUT', '/dashboard-datasets/ds1/access'], [$sent['method'], $sent['path']]);
        self::assertSame(0, $sent['body'][0]['principalType']);
    }

    public function test_hub_lists_send_module_in_query_and_header_and_ids_repeat(): void
    {
        $client = $this->client();

        $client->getInsightHub('SALES', ['$top' => 20]);
        $sent = $this->last();
        self::assertSame(['GET', '/dashboard/hub'], [$sent['method'], $sent['path']]);
        self::assertSame('moduleCode=SALES&$top=20&$skip=0&$count=true', $sent['query']);
        self::assertSame('SALES', $sent['headers']['x-dashboard-module']);

        $client->listPublishedDashboards('SALES');
        self::assertSame('SALES', $this->last()['headers']['x-dashboard-module']);

        $client->getDashboardsByIds(['a', 'b']);
        self::assertSame('id=a&id=b', $this->last()['query']);

        $client->listAllDashboards(['$orderby' => 'name asc']);
        self::assertSame('$top=50&$skip=0&$count=true&$orderby=name%20asc', $this->last()['query']);
    }

    public function test_errors_pass_through_status_and_body(): void
    {
        $result = $this->client()->getDashboard('forbidden');

        self::assertFalse($result->ok());
        self::assertSame(403, $result->status);
        self::assertSame(['message' => 'You do not have View permission on this dashboard.'], $result->data);
    }

    public function test_explicit_module_wins_over_client_default(): void
    {
        $client = $this->client('SALES');

        $client->listDataSources('HR');
        self::assertSame('HR', $this->last()['headers']['x-dashboard-module']);

        $client->withModule(null)->listDataSources();
        self::assertArrayNotHasKey('x-dashboard-module', $this->last()['headers']);
    }
}
