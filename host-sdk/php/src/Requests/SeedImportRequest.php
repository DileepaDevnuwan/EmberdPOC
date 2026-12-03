<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\ConnectorType;

final class SeedImportRequest
{
    /**
     * Item of importSeedPackage.
     *
     * @param list<array<string, mixed>> $defaultConnections every connection key of the package, built with existing() or newConnection()
     *
     * @return array{tenantId: string, defaultConnections: list<array<string, mixed>>}
     */
    public static function tenant(string $tenantId, array $defaultConnections): array
    {
        return ['tenantId' => $tenantId, 'defaultConnections' => array_values($defaultConnections)];
    }

    /**
     * @return array{key: string, code: string}
     */
    public static function existing(string $key, string $code): array
    {
        return ['key' => $key, 'code' => $code];
    }

    /**
     * @return array{key: string, new: array<string, mixed>}
     */
    public static function newConnection(
        string $key,
        string $code,
        string $name,
        ConnectorType $type,
        string $host,
        ?int $port,
        string $database,
        string $username,
        #[\SensitiveParameter] ?string $password,
        ?string $sslMode = null,
    ): array {
        $connection = [
            'code' => $code,
            'name' => $name,
            'type' => $type->name,
            'host' => $host,
            'port' => $port,
            'database' => $database,
            'username' => $username,
            'password' => $password,
        ];
        if ($sslMode !== null) {
            $connection['sslMode'] = $sslMode;
        }

        return ['key' => $key, 'new' => $connection];
    }
}
