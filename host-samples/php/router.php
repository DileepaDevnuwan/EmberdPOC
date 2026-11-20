<?php

declare(strict_types=1);

use Osos\DashboardHost\Cache\SessionTokenCache;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\PlainPhpProxy;

require getenv('OSOS_HOST_SDK_AUTOLOAD') ?: __DIR__ . '/../../host-sdk/php/vendor/autoload.php';
require __DIR__ . '/demo-users.php';
require __DIR__ . '/session-api.php';
require __DIR__ . '/own-data.php';

$path = (string) parse_url((string) ($_SERVER['REQUEST_URI'] ?? '/'), PHP_URL_PATH);
$method = (string) ($_SERVER['REQUEST_METHOD'] ?? 'GET');

if ($path === '/') {
    $path = '/index.html';
}
$webRoot = realpath(getenv('POC_WEB_ROOT') ?: __DIR__ . '/../web');
if (!str_starts_with($path, '/my-api/') && !str_contains($path, '/api/v1/embed/')) {
    $file = realpath($webRoot . $path);
    if ($file !== false && str_starts_with($file, $webRoot) && is_file($file)) {
        $types = ['html' => 'text/html', 'js' => 'text/javascript', 'css' => 'text/css', 'json' => 'application/json',
            'svg' => 'image/svg+xml', 'png' => 'image/png', 'woff2' => 'font/woff2', 'woff' => 'font/woff', 'ttf' => 'font/ttf'];
        header('Content-Type: ' . ($types[strtolower(pathinfo($file, PATHINFO_EXTENSION))] ?? 'application/octet-stream'));
        readfile($file);
        return true;
    }
    http_response_code(404);
    return true;
}

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

function json(int $status, mixed $data): bool
{
    http_response_code($status);
    header('Content-Type: application/json');
    echo json_encode($data, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE | JSON_PRESERVE_ZERO_FRACTION);
    return true;
}

function audit(string $message): void
{
    error_log('[host-audit] ' . $message);
}

function requestBody(): array
{
    return json_decode((string) file_get_contents('php://input'), true) ?: [];
}

$handled = sessionApi($method, $path);
if ($handled !== null) {
    return $handled;
}

// Way 3: the host's own data in the OSOS JSON shape. No OSOS Dashboard service call.
if (str_starts_with($path, '/my-api/own/')) {
    return ownData($method, substr($path, strlen('/my-api/own')));
}

$connection = new DashboardConnection(Config::fromEnvironment(), new SessionTokenCache());

// Way 1 and Way 2 (B): the proxy route. Every call of the OSOS elements is forwarded to the OSOS Dashboard service.
if (str_contains($path, '/api/v1/embed/')) {
    PlainPhpProxy::run($connection->proxy(), static fn (): DashboardUser => currentUser());
    return true;
}

// Way 2 (A): only the calls that need host logic get a host endpoint (hub list, create).
// Host logic first, then the OSOS Dashboard service through the client.
$client = $connection->client(currentUser());

if ($method === 'GET' && $path === '/my-api/hub') {
    $module = (string) ($_GET['module'] ?? 'SALES');
    $query = ['$top' => 50, '$skip' => 0, '$orderby' => 'CreatedDate desc'];
    $search = trim((string) ($_GET['search'] ?? ''));
    if ($search !== '') {
        $query['$filter'] = "contains(tolower(name),'" . str_replace("'", "''", strtolower($search)) . "')";
    }
    $hub = $client->getInsightHub($module, $query);
    $page = $hub->data;
    foreach ($page['items'] ?? [] as $index => $item) {
        $page['items'][$index]['name'] = $item['name'] . ' · PHP';
    }
    return json($hub->status, $page);
}

if ($method === 'POST' && $path === '/my-api/dashboards') {
    $body = requestBody();
    $module = (string) ($body['moduleCode'] ?? 'SALES');
    $code = 'PHP_' . date('YmdHis');
    $name = ($body['name'] ?? 'Dashboard') . ' ' . substr($code, -6);

    $created = $client->withModule($module)->createDashboard([
        'code' => $code,
        'name' => $name,
        'description' => $body['description'] ?? null,
        'moduleCode' => $module,
        'tags' => $body['tags'] ?? null,
        'isShared' => false,
        'isDefault' => false,
        'status' => 0,
    ]);
    if (!$created->ok()) {
        return json($created->status, $created->data);
    }
    $id = (string) $created->data;
    audit("Dashboard $code created by " . currentUser()->id);
    return json(200, ['id' => $id, 'code' => $code, 'name' => $name]);
}

return json(404, ['error' => 'Not found.']);
