<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\DashboardGrant;
use Osos\DashboardHost\Enums\DatasetAccessLevel;
use Osos\DashboardHost\Enums\PrincipalType;

final class AccessRequest
{
    /**
     * Body of savePrincipalAccess. It REPLACES every grant of the principal: send the full lists.
     *
     * @param list<array<string, mixed>> $dashboards from AccessRequest::dashboard()
     * @param list<array<string, mixed>> $datasets from AccessRequest::dataset()
     *
     * @return array{dashboards: list<array<string, mixed>>, datasets: list<array<string, mixed>>}
     */
    public static function principal(array $dashboards, array $datasets = []): array
    {
        return ['dashboards' => array_values($dashboards), 'datasets' => array_values($datasets)];
    }

    /**
     * @return array{dashboardId: string, grant: string}
     */
    public static function dashboard(string $dashboardId, string $grant = DashboardGrant::VIEW_ONLY): array
    {
        return ['dashboardId' => $dashboardId, 'grant' => DashboardGrant::assertValid($grant)];
    }

    /**
     * @param list<string> $hiddenColumns
     *
     * @return array<string, mixed>
     */
    public static function dataset(
        string $datasetDefinitionId,
        DatasetAccessLevel $level = DatasetAccessLevel::Use,
        ?string $rowRuleColumn = null,
        ?string $rowRuleAttribute = null,
        array $hiddenColumns = [],
    ): array {
        return [
            'datasetDefinitionId' => $datasetDefinitionId,
            'level' => $level->value,
            'rowRuleColumn' => $rowRuleColumn,
            'rowRuleAttribute' => $rowRuleAttribute,
            'hiddenColumns' => array_values($hiddenColumns),
        ];
    }

    /**
     * Item of saveDatasetAccess (the full grant list of one dataset). User ids are product user ids.
     *
     * @param list<string> $hiddenColumns
     *
     * @return array<string, mixed>
     */
    public static function datasetGrant(
        PrincipalType $principalType,
        string $principalId,
        DatasetAccessLevel $level = DatasetAccessLevel::Use,
        ?string $rowRuleColumn = null,
        ?string $rowRuleAttribute = null,
        array $hiddenColumns = [],
    ): array {
        return [
            'principalType' => $principalType->value,
            'principalId' => $principalId,
            'level' => $level->value,
            'rowRuleColumn' => $rowRuleColumn,
            'rowRuleAttribute' => $rowRuleAttribute,
            'hiddenColumns' => array_values($hiddenColumns),
        ];
    }
}
