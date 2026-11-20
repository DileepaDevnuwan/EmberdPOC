<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\ConnectorType;
use Osos\DashboardHost\Enums\DataSourcePrincipalType;
use Osos\DashboardHost\Enums\DataSourceSslMode;

final class DataSourceRequest
{
    /**
     * Body of createDataSource, updateDataSource and testDataSourceSettings.
     *
     * @return array{name: string, type: int, host: string, port: ?int, database: string, username: string, password: ?string, sslMode: int, commandTimeoutSeconds: int, rowLimit: int}
     */
    public static function create(
        string $name,
        ConnectorType $type,
        string $host,
        ?int $port,
        string $database,
        string $username,
        #[\SensitiveParameter] ?string $password,
        DataSourceSslMode $sslMode = DataSourceSslMode::Preferred,
        int $commandTimeoutSeconds = 300,
        int $rowLimit = 100000,
    ): array {
        return [
            'name' => $name,
            'type' => $type->value,
            'host' => $host,
            'port' => $port,
            'database' => $database,
            'username' => $username,
            'password' => $password,
            'sslMode' => $sslMode->value,
            'commandTimeoutSeconds' => $commandTimeoutSeconds,
            'rowLimit' => $rowLimit,
        ];
    }

    /**
     * Item of saveDataSourcePermissions. User principal ids here are Dashboard user GUIDs.
     *
     * @return array{principalType: int, principalId: string}
     */
    public static function permission(DataSourcePrincipalType $type, string $principalId): array
    {
        return ['principalType' => $type->value, 'principalId' => $principalId];
    }

    /**
     * Body of previewDataSourceQuery and describeDataSourceQuery.
     *
     * @param list<array<string, mixed>> $parameters
     *
     * @return array{sqlQuery: string, design: mixed, parameters: list<array<string, mixed>>}
     */
    public static function query(string $sqlQuery, mixed $design = null, array $parameters = []): array
    {
        return ['sqlQuery' => $sqlQuery, 'design' => $design, 'parameters' => array_values($parameters)];
    }
}
