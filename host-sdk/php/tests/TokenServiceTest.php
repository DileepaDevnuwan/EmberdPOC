<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use Osos\DashboardHost\Cache\InMemoryTokenCache;
use Osos\DashboardHost\Exception\TokenRequestException;

final class TokenServiceTest extends TestCase
{
    public function test_token_request_sends_client_tenant_and_user(): void
    {
        $this->connection()->tokens()->token($this->user('php-1'));

        $request = json_decode($this->tokenRequests()[0]['body'], true);
        self::assertSame('cid', $request['clientId']);
        self::assertSame('php-1', $request['tenantId']);
        self::assertSame(['id' => 'u-1', 'email' => 'u1@example.com', 'fullName' => 'User One', 'roles' => ['SALES'], 'capabilities' => ['TenantAdmin']], $request['user']);
    }

    public function test_token_is_cached_per_tenant_and_user(): void
    {
        $tokens = $this->connection()->tokens();

        $first = $tokens->token($this->user('php-1'));
        $again = $tokens->token($this->user('php-1'));
        $otherTenant = $tokens->token($this->user('php-2'));
        $otherUser = $tokens->token($this->user('php-1', 'u-2'));

        self::assertSame($first, $again);
        self::assertNotSame($first, $otherTenant);
        self::assertNotSame($otherTenant, $otherUser);
        self::assertCount(3, $this->tokenRequests());
    }

    public function test_token_is_renewed_inside_the_refresh_window(): void
    {
        $this->server->configure(['tokenTtl' => 30]);
        $tokens = $this->connection(['refresh_seconds' => 60])->tokens();

        $tokens->token($this->user());
        $tokens->token($this->user());

        self::assertCount(2, $this->tokenRequests());
    }

    public function test_cache_is_shared_through_the_cache_interface(): void
    {
        $cache = new InMemoryTokenCache();
        $this->connection([], $cache)->tokens()->token($this->user());
        $this->connection([], $cache)->tokens()->token($this->user());

        self::assertCount(1, $this->tokenRequests());
    }

    public function test_unauthorized_api_call_drops_token_and_retries_once(): void
    {
        $connection = $this->connection();
        $connection->tokens()->token($this->user());
        $this->server->configure(['revoked' => ['tok-1']]);

        $response = $connection->send($this->user(), 'GET', 'config');

        self::assertSame(200, $response->status);
        self::assertSame('tok-2', $response->decode()['token']);
        self::assertSame('tok-2', $connection->tokens()->token($this->user()));
        self::assertCount(2, $this->tokenRequests());
    }

    public function test_retry_happens_only_once(): void
    {
        $this->server->configure(['rejectAll' => true]);

        $response = $this->connection()->send($this->user(), 'GET', 'config');

        $apiCalls = array_filter($this->server->requests(), static fn (array $r): bool => $r['uri'] === '/api/v1/embed/config');
        self::assertSame(401, $response->status);
        self::assertCount(2, $apiCalls);
        self::assertCount(2, $this->tokenRequests());
    }

    public function test_wrong_client_passes_status_through_without_leaking_secret(): void
    {
        $connection = $this->connection(['client_secret' => 'wrong-secret-value']);

        $response = $connection->send($this->user(), 'GET', 'config');

        self::assertSame(401, $response->status);
        self::assertStringNotContainsString('wrong-secret-value', $response->body);

        try {
            $connection->tokens()->token($this->user());
            self::fail('Expected a token failure.');
        } catch (TokenRequestException $exception) {
            self::assertStringNotContainsString('wrong-secret-value', $exception->getMessage());
            self::assertSame(401, $exception->response->status);
        }
    }

    public function test_config_never_dumps_the_secret(): void
    {
        $config = $this->config();

        self::assertStringNotContainsString('top-secret', print_r($config, true));
        ob_start();
        var_dump($config);
        self::assertStringNotContainsString('top-secret', (string) ob_get_clean());
    }
}
