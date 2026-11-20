<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\DateDefaultMode;
use Osos\DashboardHost\Enums\FilterValueType;
use Osos\DashboardHost\Enums\Status;

final class FilterRequest
{
    /**
     * Body of createFilter / updateFilter; $options overrides any other field (defaultStringValue, renderMode, ...).
     *
     * @param array<string, mixed> $options
     *
     * @return array<string, mixed>
     */
    public static function create(
        string $code,
        string $name,
        FilterValueType $valueType,
        ?string $displayName = null,
        ?string $moduleScope = null,
        array $options = [],
    ): array {
        return array_replace([
            'code' => $code,
            'name' => $name,
            'displayName' => $displayName ?? $name,
            'description' => null,
            'moduleScope' => $moduleScope,
            'valueType' => $valueType->value,
            'filterBehavior' => null,
            'defaultStringValue' => null,
            'defaultNumberValue' => null,
            'defaultBoolValue' => null,
            'defaultDropdownValue' => null,
            'dropdownDatasetId' => null,
            'dropdownSqlQuery' => null,
            'dateDefaultMode' => DateDefaultMode::None->value,
            'dateRelativePreset' => null,
            'dateOffsetExpression' => null,
            'dateCustomFrom' => null,
            'dateCustomTo' => null,
            'status' => Status::Active->value,
            'renderMode' => null,
            'quickPresetsJson' => null,
            'defaultPreset' => null,
            'dateCustomFromAnchor' => null,
            'dateCustomToAnchor' => null,
            'dropdownValueField' => null,
            'dropdownLabelField' => null,
        ], array_map(static fn (mixed $value): mixed => $value instanceof \BackedEnum ? $value->value : $value, $options));
    }

    /**
     * Dropdown filter whose options come from a Dashboard dataset field.
     *
     * @param array<string, mixed> $options
     *
     * @return array<string, mixed>
     */
    public static function dropdown(
        string $code,
        string $name,
        string $datasetId,
        string $valueField,
        ?string $labelField = null,
        ?string $displayName = null,
        ?string $moduleScope = null,
        string $filterBehavior = 'multiselect',
        array $options = [],
    ): array {
        return self::create($code, $name, FilterValueType::Dropdown, $displayName, $moduleScope, $options + [
            'filterBehavior' => $filterBehavior,
            'dropdownDatasetId' => $datasetId,
            'dropdownValueField' => $valueField,
            'dropdownLabelField' => $labelField ?? $valueField,
        ]);
    }
}
