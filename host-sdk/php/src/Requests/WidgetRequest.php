<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\WidgetMode;

final class WidgetRequest
{
    /**
     * Raw-mode widget for addWidget / updateWidget (the client wraps it as {"widget": ...}).
     *
     * @param array<string, mixed>|string|null $config WidgetConfig (an array is JSON-encoded), see WidgetRequest::config()
     * @param array<string, mixed> $options overrides any other widget field
     *
     * @return array<string, mixed>
     */
    public static function raw(
        string $dashboardId,
        string $title,
        string $chartTemplateCode,
        string $datasetDefinitionId,
        array|string|null $config = null,
        ?int $limit = null,
        array $options = [],
    ): array {
        return array_replace(self::base($dashboardId, $title, $chartTemplateCode, WidgetMode::Raw), [
            'datasetDefinitionId' => $datasetDefinitionId,
            'widgetConfigJson' => is_array($config) ? json_encode($config, JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE) : $config,
            'limit' => $limit,
        ], $options);
    }

    /**
     * Metric-mode widget for addWidget / updateWidget.
     *
     * @param array<string, mixed> $options
     *
     * @return array<string, mixed>
     */
    public static function metric(string $dashboardId, string $title, string $chartTemplateCode, string $metricId, ?string $dimensionField = null, array $options = []): array
    {
        return array_replace(self::base($dashboardId, $title, $chartTemplateCode, WidgetMode::Metric), [
            'metricId' => $metricId,
            'dimensionField' => $dimensionField,
        ], $options);
    }

    /**
     * WidgetConfig of a Raw widget.
     *
     * @param list<array{field: string, operator: string, value: string}> $filters
     *
     * @return array<string, mixed>
     */
    public static function config(
        string $labelField,
        string $valueField,
        string $aggregation = 'SUM',
        ?string $groupByField = null,
        ?int $topN = null,
        string $sortBy = 'value',
        string $sortDir = 'desc',
        array $filters = [],
    ): array {
        return [
            'labelField' => $labelField,
            'valueField' => $valueField,
            'groupByField' => $groupByField ?? $labelField,
            'aggregation' => $aggregation,
            'filters' => array_values($filters),
            'topN' => $topN,
            'sortBy' => $sortBy,
            'sortDir' => $sortDir,
        ];
    }

    /**
     * Body of getWidgetData.
     *
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    public static function data(array $runtimeFilters = [], int $page = 1, int $pageSize = 0, bool $preview = false): array
    {
        return ['runtimeFilters' => array_values($runtimeFilters), 'page' => $page, 'pageSize' => $pageSize, 'preview' => $preview];
    }

    /**
     * Item of getWidgetDataBatch.
     *
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    public static function batchItem(string $widgetId, array $runtimeFilters = [], int $page = 1, int $pageSize = 0, bool $preview = false): array
    {
        return ['widgetId' => $widgetId] + self::data($runtimeFilters, $page, $pageSize, $preview);
    }

    /**
     * Runtime filter. Operators: = != > >= < <= contains startswith "not contains" in.
     *
     * @return array{field: string, operator: string, value: string}
     */
    public static function filter(string $field, string $operator, string $value): array
    {
        return ['field' => $field, 'operator' => $operator, 'value' => $value];
    }

    /**
     * @return array<string, mixed>
     */
    private static function base(string $dashboardId, string $title, string $chartTemplateCode, WidgetMode $mode): array
    {
        return [
            'dashboardId' => $dashboardId,
            'title' => $title,
            'chartTemplateCode' => $chartTemplateCode,
            'widgetMode' => $mode->value,
            'queryId' => null,
            'datasetDefinitionId' => null,
            'widgetConfigJson' => null,
            'widgetFormatJson' => null,
            'metricId' => null,
            'dimensionField' => null,
            'drillDownEnabled' => false,
            'drillConfigs' => null,
            'hierarchyId' => null,
            'allowedPivotHierarchies' => null,
            'allowMultiAxis' => false,
            'allowCommonFilter' => true,
            'limit' => null,
            'refreshIntervalSeconds' => null,
        ];
    }
}
