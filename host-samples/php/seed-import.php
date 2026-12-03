<?php

declare(strict_types=1);

use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Enums\ConnectorType;
use Osos\DashboardHost\Exception\SeedImportException;
use Osos\DashboardHost\Requests\DataSourceRequest;
use Osos\DashboardHost\Requests\SeedImportRequest;
use Osos\DashboardHost\SeedPackage;

require __DIR__ . '/../../host-sdk/php/vendor/autoload.php';

$baseUrl = getenv('OSOS_DASHBOARD_URL') ?: 'http://localhost:5150';
$clientId = getenv('OSOS_DASHBOARD_CLIENT_ID') ?: 'dash_dev';
$clientSecret = getenv('OSOS_DASHBOARD_CLIENT_SECRET') ?: 'dash-dev-secret-change-me';
$packagePath = $argv[1] ?? __DIR__ . '/../seed/hr-overview.json';
$stamp = (string) time();
$tenantA = 'pocphpa' . $stamp;
$tenantB = 'pocphpb' . $stamp;

$connection = new DashboardConnection(new Config($baseUrl, $clientId, $clientSecret));
$package = SeedPackage::fromFile($packagePath);
$codes = $package->connectionCodes();
$key = $package->connectionKeys()[0];

$admin = new DashboardUser('admin1', 'admin1@test.local', 'admin1', ['Staff'], ['TenantAdmin'], $tenantA);
$adminClient = $connection->client($admin);
$created = $adminClient->createDataSource(
    DataSourceRequest::create('HR DB A', ConnectorType::MySql, 'hr-a.example.local', 3306, 'hr', 'u', 'p') + ['code' => $codes[$key]]
);
echo 'create data source in ' . $tenantA . ': HTTP ' . $created->status . PHP_EOL;

$result = $adminClient->importSeedPackage($package, [
    SeedImportRequest::tenant($tenantA, [SeedImportRequest::existing($key, $codes[$key])]),
    SeedImportRequest::tenant($tenantB, [
        SeedImportRequest::newConnection($key, $codes[$key], 'HR DB B', ConnectorType::MySql, 'hr-b.example.local', 3306, 'hr', 'u', 'p'),
    ]),
]);
echo 'import: HTTP ' . $result->raw->status . PHP_EOL;
foreach ($result->results as $row) {
    echo '  ' . $row['tenantId'] . ' ' . $row['status'] . ' dashboard=' . $row['dashboardId'] . ' dataSources=' . json_encode($row['dataSources']) . PHP_EOL;
}

foreach ($result->results as $row) {
    $viewer = new DashboardUser('viewer1', 'viewer1@test.local', 'viewer1', ['Staff'], [], $row['tenantId']);
    $page = $connection->client($viewer, 'HR')->send('GET', 'dashboard/' . $row['dashboardId'], null, 'HR', ['editMode' => false]);
    $seed = is_array($page->data) ? var_export($page->data['isSystemSeed'] ?? null, true) : 'n/a';
    echo '  viewer ' . $row['tenantId'] . ': HTTP ' . $page->status . ' isSystemSeed=' . $seed . PHP_EOL;
}

$wrongSecret = new DashboardConnection(new Config($baseUrl, $clientId, 'wrong-secret'));
try {
    $wrongSecret->client($admin)->importSeedPackage($package, [
        SeedImportRequest::tenant($tenantA . 'x', [SeedImportRequest::existing($key, $codes[$key])]),
    ]);
} catch (SeedImportException $exception) {
    echo 'wrong secret: HTTP ' . $exception->status . ' ' . $exception->getMessage() . PHP_EOL;
}

try {
    $adminClient->importSeedPackage($package, [SeedImportRequest::tenant($tenantA . 'y', [])]);
} catch (SeedImportException $exception) {
    echo 'missing connections: HTTP ' . $exception->status . ' ' . implode(' | ', $exception->errors) . PHP_EOL;
}
