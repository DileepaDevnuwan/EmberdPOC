<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\DashboardExportFormat;

final class ExportRequest
{
    /**
     * Body of createExport as Excel. $widgetIds null = the full dashboard.
     *
     * @param list<string>|null $widgetIds
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    public static function excel(?array $widgetIds = null, array $runtimeFilters = [], bool $embedCharts = true, ?int $rowLimitPerSheet = null, ?string $language = null): array
    {
        return self::base(DashboardExportFormat::Excel, $widgetIds, $runtimeFilters, $language)
            + ['excel' => ['embedCharts' => $embedCharts, 'rowLimitPerSheet' => $rowLimitPerSheet], 'pdf' => null, 'png' => null];
    }

    /**
     * Body of createExport as PDF.
     *
     * @param list<string>|null $widgetIds
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    public static function pdf(string $paperSize = 'A4', string $orientation = 'Landscape', ?array $widgetIds = null, array $runtimeFilters = [], ?string $language = null): array
    {
        return self::base(DashboardExportFormat::Pdf, $widgetIds, $runtimeFilters, $language)
            + ['excel' => null, 'pdf' => ['paperSize' => $paperSize, 'orientation' => $orientation], 'png' => null];
    }

    /**
     * Body of createExport as PNG.
     *
     * @param list<string>|null $widgetIds
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    public static function png(int $scale = 1, bool $transparentBackground = false, ?array $widgetIds = null, array $runtimeFilters = [], ?string $language = null): array
    {
        return self::base(DashboardExportFormat::Png, $widgetIds, $runtimeFilters, $language)
            + ['excel' => null, 'pdf' => null, 'png' => ['scale' => $scale, 'transparentBackground' => $transparentBackground]];
    }

    /**
     * @param list<string>|null $widgetIds
     * @param list<array{field: string, operator: string, value: string}> $runtimeFilters
     *
     * @return array<string, mixed>
     */
    private static function base(DashboardExportFormat $format, ?array $widgetIds, array $runtimeFilters, ?string $language): array
    {
        return [
            'format' => $format->value,
            'fullDashboard' => $widgetIds === null,
            'widgetIds' => $widgetIds === null ? null : array_values($widgetIds),
            'runtimeFilters' => array_values($runtimeFilters),
            'widgetFilters' => null,
            'filterSummary' => null,
            'widgetImages' => null,
            'language' => $language,
        ];
    }
}
