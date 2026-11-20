<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Requests;

use Osos\DashboardHost\Enums\DashboardGrant;
use Osos\DashboardHost\Enums\PrincipalType;

final class ShareRequest
{
    /**
     * Body of shareDashboard.
     *
     * @param list<array{principalType: int, principalId: string, grant: string}> $entries from role(), user() or entry()
     *
     * @return array{shares: list<array{principalType: int, principalId: string, grant: string}>}
     */
    public static function share(array $entries): array
    {
        return ['shares' => array_values($entries)];
    }

    /**
     * @return array{principalType: int, principalId: string, grant: string}
     */
    public static function entry(PrincipalType $principalType, string $principalId, string $grant = DashboardGrant::VIEW_ONLY): array
    {
        return ['principalType' => $principalType->value, 'principalId' => $principalId, 'grant' => DashboardGrant::assertValid($grant)];
    }

    /**
     * @return array{principalType: int, principalId: string, grant: string}
     */
    public static function role(string $role, string $grant = DashboardGrant::VIEW_ONLY): array
    {
        return self::entry(PrincipalType::Role, $role, $grant);
    }

    /**
     * @return array{principalType: int, principalId: string, grant: string}
     */
    public static function user(string $productUserId, string $grant = DashboardGrant::VIEW_ONLY): array
    {
        return self::entry(PrincipalType::User, $productUserId, $grant);
    }

    /**
     * Body of unshareDashboard (sent as a DELETE body).
     *
     * @return array{principalType: int, principalId: string}
     */
    public static function unshare(PrincipalType $principalType, string $principalId): array
    {
        return ['principalType' => $principalType->value, 'principalId' => $principalId];
    }
}
