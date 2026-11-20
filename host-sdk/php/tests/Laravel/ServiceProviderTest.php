<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests\Laravel;

use Illuminate\Http\Request;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Laravel\DashboardUserResolver;
use Osos\DashboardHost\Laravel\OsosDashboardServiceProvider;
use Osos\DashboardHost\OsosDashboardClient;
use Osos\DashboardHost\Tests\MockDashboardServer;
use Orchestra\Testbench\TestCase;

final class ServiceProviderTest extends TestCase
{
    private MockDashboardServer $server;

    protected function setUp(): void
    {
        $this->server = MockDashboardServer::instance();
        $this->server->reset();
        parent::setUp();
    }

    protected function getPackageProviders($app): array
    {
        return [OsosDashboardServiceProvider::class];
    }

    protected function defineEnvironment($app): void
    {
        $app['config']->set('osos-dashboard.url', $this->server->baseUrl);
        $app['config']->set('osos-dashboard.client_id', 'cid');
        $app['config']->set('osos-dashboard.client_secret', 'top-secret');
        $app['config']->set('osos-dashboard.route.middleware', []);
        $app['config']->set('cache.default', 'array');
        $app->bind(DashboardUserResolver::class, static fn () => new class implements DashboardUserResolver {
            public function resolve(Request $request): ?DashboardUser
            {
                $tenant = $request->header('X-Test-Tenant');

                return $tenant === null ? null : new DashboardUser('u-1', 'u1@example.com', 'User One', [], ['Viewer'], $tenant);
            }
        });
    }

    public function test_catch_all_route_proxies_with_module_header(): void
    {
        $response = $this->call('GET', '/osos-dashboard/api/v1/embed/dashboard/all?$top=5&$skip=0', [], [], [], [
            'HTTP_X_TEST_TENANT' => 'php-1',
            'HTTP_X_DASHBOARD_MODULE' => 'SALES',
            'HTTP_AUTHORIZATION' => 'Bearer browser',
        ]);

        $response->assertStatus(200);
        $echo = $response->json();
        self::assertSame('/api/v1/embed/dashboard/all', $echo['path']);
        self::assertSame('$top=5&$skip=0', $echo['query']);
        self::assertSame('SALES', $echo['headers']['x-dashboard-module']);
        self::assertSame('Bearer tok-1', $echo['headers']['authorization']);
        self::assertSame('php-1', json_decode($this->server->requests()[0]['body'], true)['tenantId']);
    }

    public function test_resolver_returning_null_is_unauthorized(): void
    {
        $this->call('GET', '/osos-dashboard/api/v1/embed/config')->assertStatus(401);
        self::assertSame([], $this->server->requests());
    }

    public function test_invalid_tenant_id_is_bad_request(): void
    {
        $this->call('GET', '/osos-dashboard/api/v1/embed/config', [], [], [], ['HTTP_X_TEST_TENANT' => 'bad tenant'])->assertStatus(400);
        self::assertSame([], $this->server->requests());
    }

    public function test_client_is_resolved_for_the_current_user(): void
    {
        $this->app->instance('request', Request::create('/', 'GET', server: ['HTTP_X_TEST_TENANT' => 'php-2']));

        $client = $this->app->make(OsosDashboardClient::class);

        self::assertSame('php-2', $client->user()->tenantId);
        self::assertSame('/api/v1/embed/config', $client->getConfig()->data['path']);
    }
}
