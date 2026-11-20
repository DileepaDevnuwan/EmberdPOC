<?php

declare(strict_types=1);

use Osos\DashboardHost\Cache\SessionTokenCache;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\PlainPhpProxy;

require __DIR__ . '/../vendor/autoload.php';

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

$connection = new DashboardConnection(Config::fromEnvironment(), new SessionTokenCache());

PlainPhpProxy::run($connection->proxy(), static function (): ?DashboardUser {
    $user = $_SESSION['user'] ?? null;
    if (!is_array($user) || !isset($user['id'], $user['tenant_id'])) {
        return null;
    }

    return new DashboardUser(
        id: (string) $user['id'],
        email: (string) ($user['email'] ?? ''),
        fullName: (string) ($user['name'] ?? ''),
        roles: array_values($user['roles'] ?? []),
        capabilities: array_values($user['dashboard_capabilities'] ?? ['Viewer']),
        tenantId: (string) $user['tenant_id'],
    );
});
