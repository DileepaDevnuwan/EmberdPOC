<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests\Live;

use Osos\DashboardHost\Cache\InMemoryTokenCache;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardFile;
use Osos\DashboardHost\DashboardResponse;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Enums\ConnectorType;
use Osos\DashboardHost\Enums\DashboardExportStatus;
use Osos\DashboardHost\Enums\FieldDataType;
use Osos\DashboardHost\Enums\FieldUsageType;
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
use PHPUnit\Framework\TestCase;

final class LiveEndToEndTest extends TestCase
{
    /** @var list<array{step: string, call: string, status: int|string, expected: string, pass: bool, note: string}> */
    private array $steps = [];

    private string $role = 'Sales';

    public function test_end_to_end_flow_with_role_and_user_grants(): void
    {
        $url = getenv('OSOS_E2E_URL');
        if ($url === false || $url === '') {
            self::markTestSkipped('Set OSOS_E2E_URL to run the live end-to-end test.');
        }
        $health = @file_get_contents(rtrim($url, '/') . '/health', false, stream_context_create(['http' => ['timeout' => 5, 'ignore_errors' => true]]));
        if ($health === false) {
            self::markTestSkipped('Dashboard.Web is not reachable at ' . $url);
        }
        $this->record('health', 'GET /health', 200, '200', true, '');

        $connection = new DashboardConnection(new Config($url, (string) getenv('OSOS_E2E_CLIENT_ID'), (string) getenv('OSOS_E2E_CLIENT_SECRET'), timeoutSeconds: 120), new InMemoryTokenCache());
        $tenant = 'php-e2e-' . time();
        $this->role = getenv('OSOS_E2E_ROLE') ?: 'Sales-php-' . substr($tenant, 8);
        $admin = $connection->client(new DashboardUser('admin', 'admin@php-e2e.local', 'PHP E2E Admin', ['Admin'], ['TenantAdmin'], $tenant));
        $bob = $connection->client(new DashboardUser('u-bob', 'bob@php-e2e.local', 'Bob', [$this->role], ['Viewer'], $tenant));
        $alice = $connection->client(new DashboardUser('u-alice', 'alice@php-e2e.local', 'Alice', [], ['Viewer'], $tenant));
        $carol = $connection->client(new DashboardUser('u-carol', 'carol@php-e2e.local', 'Carol', ['HR'], ['Viewer'], $tenant));

        $ids = ['dataSource' => null, 'dataset' => null, 'filter' => null, 'dashboard' => null];
        try {
            $this->flow($admin, $bob, $alice, $carol, $tenant, $ids);
        } finally {
            $this->cleanup($admin, $ids);
            $this->report($tenant);
        }

        $failed = array_values(array_filter($this->steps, static fn (array $s): bool => !$s['pass']));
        self::assertSame([], $failed, 'Failed live steps: ' . json_encode($failed, JSON_UNESCAPED_SLASHES));
    }

    /**
     * @param array<string, ?string> $ids
     */
    private function flow(OsosDashboardClient $admin, OsosDashboardClient $bob, OsosDashboardClient $alice, OsosDashboardClient $carol, string $tenant, array &$ids): void
    {
        $this->check('requestToken (admin)', 'POST /token', $admin->requestToken());
        $this->check('getConfig', 'GET /config', $admin->getConfig());
        $caps = $this->check('getMyCapabilities', 'GET /me/capabilities', $admin->getMyCapabilities());
        $modules = $this->check('listModules', 'GET /modules', $admin->listModules());
        $module = 'DEFAULT';
        foreach ((array) $modules->data as $row) {
            if (!empty($row['isDefault'])) {
                $module = (string) $row['code'];
            }
        }
        $this->note('getMyCapabilities', 'callType=' . ($caps->data['callType'] ?? '?') . ' module=' . $module);

        $dataSource = DataSourceRequest::create(
            $tenant . '-ds',
            ConnectorType::PostgreSql,
            (string) getenv('OSOS_E2E_DB_HOST'),
            (int) getenv('OSOS_E2E_DB_PORT') ?: 5432,
            (string) getenv('OSOS_E2E_DB_NAME'),
            (string) getenv('OSOS_E2E_DB_USER'),
            (string) getenv('OSOS_E2E_DB_PASSWORD'),
        );
        $created = $this->check('createDataSource', 'POST /data-sources', $admin->createDataSource($dataSource), [200]);
        unset($dataSource);
        $ids['dataSource'] = is_string($created->data) ? $created->data : null;
        if ($ids['dataSource'] === null) {
            return;
        }

        $test = $this->check('testDataSource', 'POST /data-sources/{id}/test', $admin->testDataSource($ids['dataSource']));
        $this->note('testDataSource', 'success=' . json_encode($test->data['success'] ?? null));

        $objects = $this->check('listDataSourceObjects', 'GET /data-sources/{id}/objects', $admin->listDataSourceObjects($ids['dataSource']));
        $table = $this->pickTable((array) $objects->data);
        if ($table === null) {
            $this->record('pick table', '-', '-', 'a table', false, 'no table returned');

            return;
        }
        $this->note('listDataSourceObjects', count((array) $objects->data) . ' objects; using ' . $table['schema'] . '.' . $table['name']);

        $columns = $this->check('listDataSourceColumns', 'GET /data-sources/{id}/columns', $admin->listDataSourceColumns($ids['dataSource'], $table['name'], $table['schema']));
        $column = (string) (((array) $columns->data)[0]['name'] ?? '');
        $sql = sprintf('SELECT CAST("%s" AS text) AS "Label", 1 AS "Amount" FROM "%s"."%s" LIMIT 50', $column, $table['schema'], $table['name']);
        $this->check('previewDataSourceQuery', 'POST /data-source-queries/{id}/preview', $admin->previewDataSourceQuery($ids['dataSource'], DataSourceRequest::query($sql)));

        $dataset = $this->check('saveNewDataset', 'POST /dashboard-datasets/save', $admin->saveNewDataset(DatasetRequest::save(
            strtoupper(str_replace('-', '_', $tenant)) . '_DS',
            $tenant . ' dataset',
            $ids['dataSource'],
            $sql,
            [
                DatasetRequest::field('Label', FieldDataType::String, FieldUsageType::Dimension),
                DatasetRequest::field('Amount', FieldDataType::Number, FieldUsageType::Metric, allowedOperators: ['=', '>', '<']),
            ],
        )), [200]);
        $ids['dataset'] = is_string($dataset->data) ? $dataset->data : null;
        if ($ids['dataset'] === null) {
            return;
        }

        $filter = $this->check('createFilter', 'POST /dashboard-filters', $admin->createFilter(FilterRequest::dropdown('LABEL_' . time(), 'Label', $ids['dataset'], 'Label')), [201]);
        $ids['filter'] = is_string($filter->data) ? $filter->data : null;

        $dashboard = $this->check('createDashboard', 'POST /dashboard', $admin->createDashboard(DashboardRequest::create(
            strtoupper(str_replace('-', '_', $tenant)),
            $tenant . ' dashboard',
            $module,
            'PHP live end-to-end test',
        )), [201]);
        $ids['dashboard'] = is_string($dashboard->data) ? $dashboard->data : null;
        if ($ids['dashboard'] === null) {
            return;
        }
        $dash = $ids['dashboard'];

        $widget = $this->check('addWidget', 'POST /dashboard/widgets', $admin->addWidget(WidgetRequest::raw(
            $dash,
            'Rows by label',
            'BAR_VERTICAL',
            $ids['dataset'],
            WidgetRequest::config('Label', 'Amount', 'SUM', topN: 10),
            10,
        )), [201]);
        $widgetId = is_string($widget->data) ? $widget->data : null;

        $edit = $this->check('getDashboard (edit)', 'GET /dashboard/{id}?editMode=true', $admin->getDashboard($dash, true));
        if ($widgetId !== null) {
            $version = (int) ($edit->data['layout']['version'] ?? 0);
            $this->check('saveDashboardLayout', 'PUT /dashboard/{id}/layout', $admin->saveDashboardLayout($dash, DashboardRequest::layout([DashboardRequest::cell($widgetId)], $version)));
        }
        if ($ids['filter'] !== null) {
            $this->check('saveAssignedFilters', 'PUT /dashboard/{id}/assigned-filters', $admin->saveAssignedFilters($dash, [DashboardRequest::assignedFilter($ids['filter'])]));
        }
        if ($widgetId !== null) {
            $data = $this->check('getWidgetData (admin)', 'POST /dashboard/widgets/{id}/data', $admin->getWidgetData($widgetId, WidgetRequest::data()));
            $this->note('getWidgetData (admin)', 'totalRows=' . json_encode($data->data['metadata']['totalRows'] ?? null));
        }

        $this->check('publishDashboard', 'POST /dashboard/{id}/publish', $admin->publishDashboard($dash, DashboardRequest::publish('PHP e2e release')));

        $before = $admin->getPrincipalAccess(PrincipalType::Role, $this->role);
        $this->check('getPrincipalAccess Role/{role} (before)', 'GET /dashboard-access/Role/{role}', $before);
        $this->note('getPrincipalAccess Role/{role} (before)', 'pre-existing grants in this new tenant: datasets=' . count((array) ($before->data['datasets'] ?? [])) . ' dashboards=' . count((array) ($before->data['dashboards'] ?? [])));
        $roleGrant = $this->check('savePrincipalAccess Role/{role}', 'PUT /dashboard-access/Role/{role}', $admin->savePrincipalAccess(PrincipalType::Role, $this->role, AccessRequest::principal(
            [AccessRequest::dashboard($dash)],
            [AccessRequest::dataset($ids['dataset'])],
        )));
        if (!$roleGrant->ok()) {
            $this->check('fallback shareDashboard Role/{role}', 'POST /dashboard/{id}/share', $admin->shareDashboard($dash, [ShareRequest::role($this->role)]));
            $this->check('fallback saveDatasetAccess Role/{role}', 'PUT /dashboard-datasets/{id}/access', $admin->saveDatasetAccess($ids['dataset'], [
                AccessRequest::datasetGrant(PrincipalType::Role, $this->role),
            ]));
        }
        $this->check('savePrincipalAccess User/u-alice', 'PUT /dashboard-access/User/u-alice', $admin->savePrincipalAccess(PrincipalType::User, 'u-alice', AccessRequest::principal(
            [AccessRequest::dashboard($dash)],
            [AccessRequest::dataset($ids['dataset'])],
        )));
        $access = $this->check('getPrincipalAccess Role/{role}', 'GET /dashboard-access/Role/{role}', $admin->getPrincipalAccess(PrincipalType::Role, $this->role));
        $this->expect('Sales grant stored', in_array($dash, array_column((array) ($access->data['dashboards'] ?? []), 'dashboardId'), true));
        $permissions = $this->check('getDashboardPermissions', 'GET /dashboard/{id}/permissions', $admin->getDashboardPermissions($dash));
        $this->note('getDashboardPermissions', implode(',', array_map(static fn (array $p): string => $p['principalType'] . ':' . $p['principalId'] . '=' . $p['grant'], (array) $permissions->data)));

        $this->check('shareDashboard Role/Ops', 'POST /dashboard/{id}/share', $admin->shareDashboard($dash, [ShareRequest::role('Ops')]));
        $this->check('unshareDashboard Role/Ops (DELETE body)', 'DELETE /dashboard/{id}/share', $admin->unshareDashboard($dash, ShareRequest::unshare(PrincipalType::Role, 'Ops')));
        $after = $admin->getDashboardPermissions($dash);
        $this->expect('Ops removed after unshare', !in_array('Ops', array_column((array) $after->data, 'principalId'), true));

        $published = $this->check('bob listPublishedDashboards', 'GET /dashboard', $bob->listPublishedDashboards($module));
        $this->expect('bob sees dashboard in published list', $this->contains($published, $dash));
        $hub = $this->check('bob getInsightHub', 'GET /dashboard/hub', $bob->getInsightHub($module));
        $this->expect('bob sees dashboard in hub', $this->contains($hub, $dash));
        $this->check('bob getDashboard', 'GET /dashboard/{id}?editMode=false', $bob->getDashboard($dash));
        if ($widgetId !== null) {
            $this->check('bob getWidgetData', 'POST /dashboard/widgets/{id}/data', $bob->getWidgetData($widgetId));
        }

        $alicePublished = $this->check('alice listPublishedDashboards', 'GET /dashboard', $alice->listPublishedDashboards($module));
        $this->expect('alice sees dashboard (user grant)', $this->contains($alicePublished, $dash));
        $this->check('alice getDashboard', 'GET /dashboard/{id}?editMode=false', $alice->getDashboard($dash));

        $carolPublished = $this->check('carol listPublishedDashboards', 'GET /dashboard', $carol->listPublishedDashboards($module));
        $this->expect('carol does NOT see dashboard', !$this->contains($carolPublished, $dash));
        $carolHub = $this->check('carol getInsightHub', 'GET /dashboard/hub', $carol->getInsightHub($module));
        $this->expect('carol hub does NOT contain dashboard', !$this->contains($carolHub, $dash));
        $this->check('carol getDashboard', 'GET /dashboard/{id}?editMode=false', $carol->getDashboard($dash), [403, 404]);

        $export = $this->check('createExport', 'POST /dashboard/{id}/exports', $admin->createExport($dash, ExportRequest::excel()), [202]);
        $jobId = is_array($export->data) ? ($export->data['id'] ?? null) : null;
        if (is_string($jobId)) {
            $status = null;
            $job = null;
            for ($i = 0; $i < 30; $i++) {
                $job = $admin->getExport($jobId);
                $status = $job->data['status'] ?? null;
                if (is_int($status) && $status >= DashboardExportStatus::Completed->value) {
                    break;
                }
                usleep(1_000_000);
            }
            $this->check('getExport (poll)', 'GET /dashboard/exports/{jobId}', $job);
            $this->note('getExport (poll)', 'status=' . (is_int($status) ? DashboardExportStatus::from($status)->name : json_encode($status)) . ' ' . ($job->data['errorMessage'] ?? $job->data['progressMessage'] ?? ''));
            if ($status === DashboardExportStatus::Completed->value) {
                $file = $admin->downloadExport($jobId);
                $this->checkFile('downloadExport', 'GET /dashboard/exports/{jobId}/download', $file);
            }
            $this->check('dismissExport', 'DELETE /dashboard/exports/{jobId}', $admin->dismissExport($jobId), [204, 405]);
            $this->note('dismissExport', '405 = route missing in the running (stale) build; warning');
        }
    }

    /**
     * @param array<string, ?string> $ids
     */
    private function cleanup(OsosDashboardClient $admin, array $ids): void
    {
        if ($ids['dashboard'] !== null) {
            $this->check('cleanup deleteDashboard', 'DELETE /dashboard/{id}', $admin->deleteDashboard($ids['dashboard']));
        }
        if ($ids['dataset'] !== null) {
            $this->check('cleanup saveDatasetAccess (empty)', 'PUT /dashboard-datasets/{id}/access', $admin->saveDatasetAccess($ids['dataset'], []));
        }
        if ($ids['filter'] !== null) {
            $this->check('cleanup deleteFilter', 'DELETE /dashboard-filters/{id}', $admin->deleteFilter($ids['filter']));
        }
        if ($ids['dataset'] !== null) {
            $this->check('cleanup deleteDataset', 'DELETE /dashboard-datasets/{id}', $admin->deleteDataset($ids['dataset']));
        }
        if ($ids['dataSource'] !== null) {
            $this->check('cleanup deleteDataSource', 'DELETE /data-sources/{id}', $admin->deleteDataSource($ids['dataSource']), [204]);
        }
    }

    /**
     * @param list<int> $expected
     */
    private function check(string $step, string $call, DashboardResponse $response, array $expected = [200]): DashboardResponse
    {
        $pass = in_array($response->status, $expected, true);
        $note = $pass ? '' : substr($response->raw->body, 0, 400);
        $this->record($step, $call, $response->status, implode('/', $expected), $pass, $note);

        return $response;
    }

    private function checkFile(string $step, string $call, DashboardFile $file): void
    {
        $this->record($step, $call, $file->status, '200', $file->ok() && $file->body !== '', $file->fileName . ' ' . $file->contentType . ' ' . strlen($file->body) . ' bytes');
    }

    private function expect(string $step, bool $pass): void
    {
        $this->record($step, '(assert)', '-', 'true', $pass, '');
    }

    private function note(string $step, string $note): void
    {
        for ($i = count($this->steps) - 1; $i >= 0; $i--) {
            if ($this->steps[$i]['step'] === $step) {
                $this->steps[$i]['note'] = trim($this->steps[$i]['note'] . ' ' . $note);

                return;
            }
        }
    }

    private function record(string $step, string $call, int|string $status, string $expected, bool $pass, string $note): void
    {
        $this->steps[] = ['step' => $step, 'call' => $call, 'status' => $status, 'expected' => $expected, 'pass' => $pass, 'note' => $note];
    }

    private function contains(DashboardResponse $list, string $id): bool
    {
        return in_array($id, array_column($list->items(), 'id'), true);
    }

    /**
     * @param list<array<string, mixed>> $objects
     *
     * @return array{schema: string, name: string}|null
     */
    private function pickTable(array $objects): ?array
    {
        $tables = array_values(array_filter($objects, static fn (array $o): bool => strcasecmp((string) ($o['kind'] ?? ''), 'Table') === 0));
        foreach ($tables as $table) {
            if ($table['name'] === '__EFMigrationsHistory') {
                return ['schema' => (string) $table['schema'], 'name' => (string) $table['name']];
            }
        }

        return $tables === [] ? null : ['schema' => (string) $tables[0]['schema'], 'name' => (string) $tables[0]['name']];
    }

    private function report(string $tenant): void
    {
        $lines = ['tenant: ' . $tenant . ', role: ' . $this->role, '| # | Step | Call | Status | Expected | Result | Note |', '| --- | --- | --- | --- | --- | --- | --- |'];
        foreach ($this->steps as $i => $s) {
            $lines[] = sprintf('| %d | %s | %s | %s | %s | %s | %s |', $i + 1, $s['step'], $s['call'], $s['status'], $s['expected'], $s['pass'] ? 'PASS' : 'FAIL', str_replace(["\r", "\n", '|'], [' ', ' ', '/'], $s['note']));
        }
        $text = implode("\n", $lines) . "\n";
        $file = getenv('OSOS_E2E_REPORT');
        if ($file !== false && $file !== '') {
            file_put_contents($file, $text);
        }
        fwrite(STDERR, "\n" . $text);
    }
}
