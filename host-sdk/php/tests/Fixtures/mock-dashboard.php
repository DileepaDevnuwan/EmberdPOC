<?php

declare(strict_types=1);

$stateFile = (string) getenv('MOCK_STATE_FILE');
$state = is_file($stateFile) ? json_decode((string) file_get_contents($stateFile), true) : null;
$state ??= ['tokensIssued' => 0, 'tokenTtl' => 3600, 'revoked' => [], 'rejectAll' => false, 'requests' => []];

$method = $_SERVER['REQUEST_METHOD'];
$path = (string) parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
$body = (string) file_get_contents('php://input');
$headers = [];
foreach ($_SERVER as $name => $value) {
    if (str_starts_with($name, 'HTTP_')) {
        $headers[strtolower(str_replace('_', '-', substr($name, 5)))] = $value;
    }
}
if (isset($_SERVER['CONTENT_TYPE'])) {
    $headers['content-type'] = $_SERVER['CONTENT_TYPE'];
}

$reply = static function (int $status, mixed $payload, array $extra = []) use (&$state, $stateFile): void {
    file_put_contents($stateFile, json_encode($state));
    http_response_code($status);
    foreach ($extra as $name => $value) {
        header($name . ': ' . $value);
    }
    if (is_string($payload)) {
        echo $payload;
        return;
    }
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($payload);
};

if ($path === '/__mock/state') {
    $reply(200, $state);
    return;
}
if ($path === '/__mock/configure') {
    $state = array_merge($state, json_decode($body, true) ?? []);
    $reply(200, $state);
    return;
}

$state['requests'][] = ['method' => $method, 'uri' => $_SERVER['REQUEST_URI'], 'headers' => $headers, 'body' => $body];

if ($path === '/api/v1/embed/token' && $method === 'POST') {
    $request = json_decode($body, true);
    if (($request['clientId'] ?? null) !== 'cid' || ($request['clientSecret'] ?? null) !== 'top-secret') {
        $reply(401, ['title' => 'Unknown client.']);
        return;
    }
    if (isset($request['tenantId']) && !preg_match('/^[A-Za-z0-9._-]+$/', (string) $request['tenantId'])) {
        $reply(400, ['title' => 'Invalid tenantId.']);
        return;
    }
    $state['tokensIssued']++;
    $token = 'tok-' . $state['tokensIssued'];
    $reply(200, [
        'token' => $token,
        'expiresAt' => gmdate('Y-m-d\TH:i:s\Z', time() + (int) $state['tokenTtl']),
        'warning' => null,
    ]);
    return;
}

$token = substr((string) ($headers['authorization'] ?? ''), 7);
if ($state['rejectAll'] || $token === '' || in_array($token, $state['revoked'], true)) {
    $reply(401, ['title' => 'Unauthorized']);
    return;
}

if ($path === '/api/v1/embed/dashboard/exports/job-1/download') {
    $reply(200, "PK\x03\x04\x00\xFF\x00binary", [
        'Content-Type' => 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'Content-Disposition' => 'attachment; filename="sales.xlsx"',
        'X-Internal' => 'hidden',
    ]);
    return;
}
if ($path === '/api/v1/embed/dashboard/forbidden') {
    $reply(403, ['message' => 'You do not have View permission on this dashboard.']);
    return;
}
if ($path === '/api/v1/embed/dashboard/missing') {
    $reply(404, ['title' => 'Dashboard not found.']);
    return;
}

$reply(200, [
    'method' => $method,
    'path' => $path,
    'query' => $_SERVER['QUERY_STRING'] ?? '',
    'token' => $token,
    'headers' => $headers,
    'body' => $body,
]);
