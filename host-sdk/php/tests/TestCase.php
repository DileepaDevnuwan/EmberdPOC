<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use Osos\DashboardHost\Cache\InMemoryTokenCache;
use Osos\DashboardHost\Cache\TokenCache;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardUser;
use PHPUnit\Framework\TestCase as BaseTestCase;

abstract class TestCase extends BaseTestCase
{
    protected MockDashboardServer $server;

    protected function setUp(): void
    {
        $this->server = MockDashboardServer::instance();
        $this->server->reset();
    }

    protected function config(array $overrides = []): Config
    {
        return Config::fromArray($overrides + [
            'url' => $this->server->baseUrl,
            'client_id' => 'cid',
            'client_secret' => 'top-secret',
        ]);
    }

    protected function connection(array $overrides = [], ?TokenCache $cache = null): DashboardConnection
    {
        return new DashboardConnection($this->config($overrides), $cache ?? new InMemoryTokenCache());
    }

    protected function user(string $tenantId = 'php-1', string $id = 'u-1'): DashboardUser
    {
        return new DashboardUser($id, 'u1@example.com', 'User One', ['SALES'], ['TenantAdmin'], $tenantId);
    }

    /**
     * @return list<array{method: string, uri: string, headers: array<string, string>, body: string}>
     */
    protected function tokenRequests(): array
    {
        return array_values(array_filter($this->server->requests(), static fn (array $r): bool => $r['uri'] === '/api/v1/embed/token'));
    }
}
