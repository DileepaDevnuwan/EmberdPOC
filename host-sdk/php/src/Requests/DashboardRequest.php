<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\Status;

final class DashboardRequest
{
    /**
     * Body of createDashboard. moduleCode "GLOBAL" shows the dashboard in every module.
     *
     * @return array<string, mixed>
     */
    public static function create(
        string $code,
        string $name,
        string $moduleCode,
        ?string $description = null,
        ?string $tags = null,
        bool $isShared = false,
        bool $isDefault = false,
        Status $status = Status::Active,
    ): array {
        return [
            'code' => $code,
            'name' => $name,
            'description' => $description,
            'moduleCode' => $moduleCode,
            'isShared' => $isShared,
            'isDefault' => $isDefault,
            'tags' => $tags,
            'status' => $status->value,
        ];
    }

    /**
     * Body of updateDashboard.
     *
     * @return array<string, mixed>
     */
    public static function update(
        string $id,
        string $code,
        string $name,
        string $moduleCode,
        ?string $description = null,
        ?string $tags = null,
        bool $isShared = false,
        bool $isDefault = false,
        Status $status = Status::Active,
    ): array {
        return ['id' => $id] + self::create($code, $name, $moduleCode, $description, $tags, $isShared, $isDefault, $status);
    }

    /**
     * Body of publishDashboard.
     *
     * @return array{changeNote: string}
     */
    public static function publish(string $changeNote): array
    {
        return ['changeNote' => $changeNote];
    }

    /**
     * Body of rollbackDashboard.
     *
     * @return array{targetVersionNumber: int}
     */
    public static function rollback(int $targetVersionNumber): array
    {
        return ['targetVersionNumber' => $targetVersionNumber];
    }

    /**
     * Body of cloneDashboard.
     *
     * @return array<string, mixed>
     */
    public static function clone(string $parentDashboardId, ?string $name = null, ?string $code = null, ?string $description = null, ?string $tags = null): array
    {
        return ['parentDashboardId' => $parentDashboardId, 'name' => $name, 'code' => $code, 'description' => $description, 'tags' => $tags];
    }

    /**
     * Body of saveDashboardLayout. $version is layout.version from getDashboard($id, true).
     *
     * @param list<array{widgetId: string, x: int, y: int, cols: int, rows: int}> $cells from DashboardRequest::cell()
     *
     * @return array<string, mixed>
     */
    public static function layout(array $cells, int $version, int $gridColumns = 12, int $rowHeightPx = 100): array
    {
        return [
            'layoutData' => json_encode(array_values($cells), JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES),
            'gridColumns' => $gridColumns,
            'rowHeightPx' => $rowHeightPx,
            'version' => $version,
        ];
    }

    /**
     * @return array{widgetId: string, x: int, y: int, cols: int, rows: int}
     */
    public static function cell(string $widgetId, int $x = 0, int $y = 0, int $cols = 6, int $rows = 4): array
    {
        return ['widgetId' => $widgetId, 'x' => $x, 'y' => $y, 'cols' => $cols, 'rows' => $rows];
    }

    /**
     * Item of saveAssignedFilters.
     *
     * @return array{filterDefinitionId: string, displayOrder: int, defaultValueOverrideJson: ?string}
     */
    public static function assignedFilter(string $filterDefinitionId, int $displayOrder = 0, ?string $defaultValueOverrideJson = null): array
    {
        return [
            'filterDefinitionId' => $filterDefinitionId,
            'displayOrder' => $displayOrder,
            'defaultValueOverrideJson' => $defaultValueOverrideJson,
        ];
    }
}
