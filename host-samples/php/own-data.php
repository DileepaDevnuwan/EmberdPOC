<?php

declare(strict_types=1);

/*
 * Way 3: the host's own endpoints answer from the host's own data. There is no OSOS Dashboard service call.
 * The host keeps dashboards in its own format and its own sales rows, and formats each answer as the OSOS
 * elements expect (the same JSON shape the OSOS Dashboard service returns).
 */

function ownDataRoot(): string
{
    return getenv('POC_OWN_DATA') ?: __DIR__ . '/../own-data';
}

function ownJson(string $file): array
{
    return json_decode((string) file_get_contents(ownDataRoot() . '/' . $file), true);
}

/** The host's own dashboards: the seed file plus the ones created in this session. */
function ownDashboards(): array
{
    $dashboards = [];
    foreach (ownJson('dashboards.json') as $dashboard) {
        $dashboards[$dashboard['id']] = $dashboard + ['createdDate' => '2026-01-01T00:00:00'];
    }
    return array_merge($dashboards, $_SESSION['own_dashboards'] ?? []);
}

function ownFind(string $id): ?array
{
    return ownDashboards()[$id] ?? null;
}

function ownWidget(string $id): ?array
{
    foreach (ownDashboards() as $dashboard) {
        foreach ($dashboard['widgets'] as $widget) {
            if ($widget['id'] === $id) {
                return $widget;
            }
        }
    }
    return null;
}

function uuid(): string
{
    $bytes = random_bytes(16);
    $bytes[6] = chr(ord($bytes[6]) & 0x0f | 0x40);
    $bytes[8] = chr(ord($bytes[8]) & 0x3f | 0x80);
    return vsprintf('%s%s-%s-%s-%s-%s%s%s', str_split(bin2hex($bytes), 4));
}

function ownData(string $method, string $path): bool
{
    if (session_status() === PHP_SESSION_NONE) {
        session_start();
    }

    if ($method === 'GET' && $path === '/hub') {
        $items = array_values(array_map(static fn (array $dashboard): array => [
            'id' => $dashboard['id'],
            'code' => $dashboard['code'],
            'name' => $dashboard['name'],
            'description' => $dashboard['description'],
            'moduleCode' => $dashboard['moduleCode'],
            'publishState' => 1,
            'publishedVersion' => 1,
            'status' => 0,
            'widgetCount' => count($dashboard['widgets']),
            'createdDate' => $dashboard['createdDate'],
        ], ownDashboards()));
        usort($items, static fn (array $a, array $b): int => strcmp($b['createdDate'], $a['createdDate']));
        return json(200, ['count' => count($items), 'items' => $items, 'favoriteIds' => []]);
    }

    if ($method === 'POST' && $path === '/dashboards') {
        $body = requestBody();
        $code = 'OWN_' . date('YmdHis');
        $dashboard = [
            'id' => uuid(),
            'code' => $code,
            'name' => ($body['name'] ?? 'Dashboard') . ' ' . substr($code, -6) . ' (host data)',
            'description' => $body['description'] ?? '',
            'moduleCode' => $body['moduleCode'] ?? 'SALES',
            'createdDate' => date('Y-m-d\TH:i:s'),
            'widgets' => [[
                'id' => uuid(), 'title' => 'Sales by branch', 'chartTemplateCode' => 'BAR_VERTICAL',
                'labelField' => 'branch', 'valueField' => 'amount', 'x' => 0, 'y' => 0, 'cols' => 12, 'rows' => 4,
            ]],
        ];
        $_SESSION['own_dashboards'][$dashboard['id']] = $dashboard;
        return json(200, ['id' => $dashboard['id'], 'code' => $code]);
    }

    if ($method === 'GET' && preg_match('#^/dashboards/([0-9a-f-]{36})$#', $path, $m)) {
        $own = ownFind($m[1]);
        if ($own === null) {
            return json(404, ['message' => 'Not found in the host\'s own data.']);
        }
        $widgets = [];
        $cells = [];
        foreach ($own['widgets'] as $order => $widget) {
            $widgets[] = [
                'id' => $widget['id'],
                'title' => $widget['title'],
                'chartTemplateCode' => $widget['chartTemplateCode'],
                'widgetMode' => 0,
                'datasetDefinitionId' => '0c000000-0000-4000-8000-000000000001',
                'widgetConfigJson' => json_encode([
                    'labelField' => $widget['labelField'],
                    'valueField' => $widget['valueField'],
                    'groupByField' => $widget['labelField'],
                    'aggregation' => 'SUM',
                ]),
                'widgetFormatJson' => '{}',
                'displayOrder' => $order,
                'drillDownEnabled' => false,
                'allowCommonFilter' => false,
                'drillConfigs' => [],
            ];
            $cells[] = ['widgetId' => $widget['id'], 'x' => $widget['x'], 'y' => $widget['y'], 'cols' => $widget['cols'], 'rows' => $widget['rows']];
        }
        return json(200, [
            'id' => $own['id'],
            'code' => $own['code'],
            'name' => $own['name'],
            'description' => $own['description'],
            'moduleCode' => $own['moduleCode'],
            'isShared' => false, 'isDefault' => false, 'isChild' => false,
            'publishState' => 1, 'currentVersion' => 1, 'publishedVersion' => 1,
            'canEdit' => false, 'canClone' => false, 'status' => 0,
            'layout' => ['dashboardId' => $own['id'], 'layoutData' => json_encode($cells), 'gridColumns' => 12, 'rowHeightPx' => 100, 'version' => 1],
            'widgets' => $widgets,
            'permissions' => [],
        ]);
    }

    if ($method === 'GET' && preg_match('#^/dashboards/[0-9a-f-]{36}/filters$#', $path)) {
        return json(200, []);
    }

    if ($method === 'GET' && $path === '/chart-templates') {
        return json(200, ownJson('chart-templates.json'));
    }

    if ($method === 'GET' && $path === '/exports') {
        return json(200, []);
    }

    if ($method === 'POST' && preg_match('#^/widgets/([0-9a-f-]{36})/data$#', $path, $m)) {
        $widget = ownWidget($m[1]);
        if ($widget === null) {
            return json(404, ['message' => 'Not found in the host\'s own data.']);
        }
        $label = $widget['labelField'];
        $value = $widget['valueField'];
        $totals = [];
        foreach (ownJson('sales.json') as $row) {
            $totals[$row[$label]] = ($totals[$row[$label]] ?? 0) + (float) $row[$value];
        }
        $dataShape = 0;
        foreach (ownJson('chart-templates.json') as $template) {
            if ($template['code'] === $widget['chartTemplateCode']) {
                $dataShape = (int) $template['dataShape'];
            }
        }
        $data = ['rawRows' => array_map(static fn ($name, $amount) => [$label => $name, $value => $amount], array_keys($totals), $totals)];
        if ($dataShape === 1) {
            $data['slicePayload'] = ['data' => array_map(static fn ($name, $amount) => ['name' => $name, 'value' => $amount], array_keys($totals), $totals)];
        } else {
            $data['xyPayload'] = ['labels' => array_map('strval', array_keys($totals)), 'values' => array_values($totals), 'kpi' => array_sum($totals)];
        }
        $data['metadata'] = [
            'dataShape' => $dataShape, 'totalRows' => count($totals), 'executionMs' => 1, 'drillLevel' => 0,
            'drillContext' => [], 'pageNumber' => 0, 'pageSize' => 0, 'totalPages' => 0,
            'valueIsPercent' => false, 'drillMode' => 0,
        ];
        $data['metricMeta'] = null;
        return json(200, $data);
    }

    return json(404, ['error' => 'Not found.']);
}
