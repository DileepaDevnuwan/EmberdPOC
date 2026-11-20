<?php

declare(strict_types=1);

use Osos\DashboardHost\DashboardUser;

/*
 * The four demo users of this host. A real product reads its own users table; the ids, roles and attributes here
 * are what the Dashboard token carries, so role grants on the Access page must use these role names.
 */

const POC_TENANT = 'poc-php';
const POC_DEFAULT_USER = 'php-admin';
const POC_ROLES = ['Admin', 'Designer', 'Sales', 'HR'];

/** @return array<string, DashboardUser> */
function demoUsers(): array
{
    $users = [
        new DashboardUser('php-admin', 'php-admin@poc.local', 'Admin', ['Admin'], ['TenantAdmin'], POC_TENANT),
        new DashboardUser('php-designer', 'php-designer@poc.local', 'Designer', ['Designer'], ['Viewer', 'Builder', 'DatasetAdmin'], POC_TENANT),
        new DashboardUser('php-sales', 'php-sales@poc.local', 'Sales viewer', ['Sales'], ['Viewer'], POC_TENANT, ['region' => ['North']]),
        new DashboardUser('php-hr', 'php-hr@poc.local', 'HR viewer', ['HR'], ['Viewer'], POC_TENANT),
    ];
    return array_column(array_map(static fn (DashboardUser $user): array => ['id' => $user->id, 'user' => $user], $users), 'user', 'id');
}

/** The signed-in user: the demo user picked in the header, kept in the PHP session. */
function currentUser(): DashboardUser
{
    $users = demoUsers();
    return $users[$_SESSION['poc_user_id'] ?? ''] ?? $users[POC_DEFAULT_USER];
}

function describeUser(DashboardUser $user): array
{
    return [
        'id' => $user->id,
        'name' => $user->fullName,
        'roles' => $user->roles,
        'capabilities' => $user->capabilities,
        'attributes' => (object) $user->attributes,
    ];
}
