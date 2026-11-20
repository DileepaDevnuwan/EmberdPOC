<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\DataSourceType;
use Osos\DashboardHost\Enums\FieldDataType;
use Osos\DashboardHost\Enums\FieldUsageType;
use Osos\DashboardHost\Enums\Status;

final class DatasetRequest
{
    /**
     * Body of saveNewDataset / saveExistingDataset (id null = new).
     *
     * @param list<array<string, mixed>> $fields from DatasetRequest::field()
     * @param list<array<string, mixed>> $parameters from DatasetRequest::parameter()
     *
     * @return array<string, mixed>
     */
    public static function save(
        string $code,
        string $name,
        string $dataSourceId,
        string $sqlQuery,
        array $fields,
        ?string $moduleScope = null,
        ?string $description = null,
        array $parameters = [],
        ?string $id = null,
        bool $isActive = true,
        Status $status = Status::Active,
        ?string $queryDesignJson = null,
    ): array {
        return [
            'id' => $id,
            'code' => $code,
            'name' => $name,
            'description' => $description,
            'moduleScope' => $moduleScope,
            'dataSourceType' => DataSourceType::DirectSql->value,
            'sourceDatasetId' => null,
            'connectionString' => null,
            'sqlQuery' => $sqlQuery,
            'isActive' => $isActive,
            'fields' => array_values($fields),
            'status' => $status->value,
            'dbProvider' => null,
            'dataSourceId' => $dataSourceId,
            'queryDesignJson' => $queryDesignJson,
            'parameters' => array_values($parameters),
        ];
    }

    /**
     * Field of saveNewDataset / saveExistingDataset: dataType and usageType are sent as names ("Number", "Metric").
     *
     * @param list<string> $allowedOperators
     *
     * @return array<string, mixed>
     */
    public static function field(
        string $fieldName,
        FieldDataType $dataType,
        FieldUsageType $usageType,
        ?string $displayName = null,
        ?bool $xAxis = null,
        ?bool $yAxis = null,
        bool $zAxis = false,
        array $allowedOperators = ['=', '!=', 'in'],
        ?string $id = null,
    ): array {
        return [
            'id' => $id,
            'fieldName' => $fieldName,
            'displayName' => $displayName ?? $fieldName,
            'dataType' => $dataType === FieldDataType::Json ? 'JSON' : $dataType->name,
            'usageType' => $usageType->name,
            'xAxis' => $xAxis ?? $usageType !== FieldUsageType::Metric,
            'yAxis' => $yAxis ?? $usageType !== FieldUsageType::Dimension,
            'zAxis' => $zAxis,
            'allowedOperators' => array_values($allowedOperators),
        ];
    }

    /**
     * Body of addDatasetField / updateDatasetField: dataType and usageType are integers here.
     *
     * @param list<string> $allowedOperators
     *
     * @return array<string, mixed>
     */
    public static function fieldDefinition(
        string $fieldName,
        FieldDataType $dataType,
        FieldUsageType $usageType,
        ?string $displayName = null,
        ?bool $allowForXAxis = null,
        ?bool $allowForYAxis = null,
        bool $allowForZAxis = false,
        array $allowedOperators = ['=', '!=', 'in'],
        ?string $description = null,
        bool $isCommonFilter = false,
        ?string $commonFilterName = null,
    ): array {
        return [
            'fieldName' => $fieldName,
            'displayName' => $displayName ?? $fieldName,
            'dataType' => $dataType->value,
            'usageType' => $usageType->value,
            'allowForXAxis' => $allowForXAxis ?? $usageType !== FieldUsageType::Metric,
            'allowForYAxis' => $allowForYAxis ?? $usageType !== FieldUsageType::Dimension,
            'allowForZAxis' => $allowForZAxis,
            'allowedOperatorsJson' => json_encode(array_values($allowedOperators), JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES),
            'description' => $description,
            'isCommonFilter' => $isCommonFilter,
            'commonFilterName' => $commonFilterName,
            'filterBehavior' => null,
            'dropdownDatasetId' => null,
            'dropdownSqlQuery' => null,
        ];
    }

    /**
     * Item of saveDatasetParameters and of the parameters list of save().
     *
     * @return array{parameterName: string, displayName: string, defaultValue: ?string, isRequired: bool}
     */
    public static function parameter(string $parameterName, ?string $displayName = null, ?string $defaultValue = null, bool $isRequired = false): array
    {
        return [
            'parameterName' => $parameterName,
            'displayName' => $displayName ?? $parameterName,
            'defaultValue' => $defaultValue,
            'isRequired' => $isRequired,
        ];
    }

    /**
     * Body of previewDatasetAs.
     *
     * @param list<string>|null $roles
     * @param array<string, list<string>>|null $attributes
     *
     * @return array<string, mixed>
     */
    public static function previewAs(?string $userId = null, ?array $roles = null, ?array $attributes = null, ?int $limit = null): array
    {
        return ['principal' => ['roles' => $roles, 'userId' => $userId, 'attributes' => $attributes], 'limit' => $limit];
    }
}
