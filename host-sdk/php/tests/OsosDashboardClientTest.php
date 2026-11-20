<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

final class OsosDashboardClientTest extends TestCase
{
    public function test_get_dashboard_by_id_with_edit_mode(): void
    {
        $result = $this->connection()->client($this->user())->getDashboard('a b', true);

        self::assertTrue($result->ok());
        self::assertSame('GET', $result->data['method']);
        self::assertSame('/api/v1/embed/dashboard/a%20b', $result->data['path']);
        self::assertSame('editMode=true', $result->data['query']);
    }

    public function test_list_helpers_send_odata_paging(): void
    {
        $client = $this->connection()->client($this->user());

        self::assertSame('$top=20&$skip=40&$count=true', $client->listDashboards(20, 40)->data['query']);
        self::assertSame('/api/v1/embed/dashboard/all', $client->listDashboards()->data['path']);
        self::assertSame('moduleScope=SALES&$top=50&$skip=0&$count=true', $client->listFilters('SALES')->data['query']);
        self::assertSame('/api/v1/embed/dashboard/semantic/hierarchies', $client->listHierarchies()->data['path']);
        self::assertSame("\$top=50&\$skip=0&\$count=true&\$filter=contains%28tolower%28name%29%2C%27abc%27%29", $client->listDatasets(filter: "contains(tolower(name),'abc')")->data['query']);

        $hub = $client->listHubDashboards('SALES');
        self::assertSame('SALES', $hub->data['headers']['x-dashboard-module']);
        self::assertSame('moduleCode=SALES&$top=200&$skip=0&$count=true', $hub->data['query']);
    }

    public function test_create_sends_json_body_and_module_header(): void
    {
        $result = $this->connection()->client($this->user())->createDashboard(['code' => 'D1', 'name' => 'D1', 'moduleCode' => 'DEFAULT']);

        self::assertSame('POST', $result->data['method']);
        self::assertSame(['code' => 'D1', 'name' => 'D1', 'moduleCode' => 'DEFAULT'], json_decode($result->data['body'], true));
        self::assertSame('DEFAULT', $result->data['headers']['x-dashboard-module']);
        self::assertSame('application/json', $result->data['headers']['content-type']);
    }

    public function test_delete_and_error_status(): void
    {
        $client = $this->connection()->client($this->user());

        self::assertSame('DELETE', $client->deleteDataset('7')->data['method']);
        $missing = $client->send('GET', 'dashboard/missing');
        self::assertFalse($missing->ok());
        self::assertSame(404, $missing->status);
    }
}
