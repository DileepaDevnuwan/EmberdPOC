<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

final class DashboardProxyTest extends TestCase
{
    public function test_forwards_method_path_query_body_and_allowed_headers_only(): void
    {
        $proxy = $this->connection(['parameters' => ['region' => 'LK']])->proxy();

        $response = $proxy->handle(
            'post',
            'dashboard',
            '$top=10&$skip=0&$count=true',
            '{"name":"x"}',
            [
                'Content-Type' => 'application/json',
                'X-Dashboard-Module' => ['SALES'],
                'Authorization' => 'Bearer browser-token',
                'Cookie' => 'laravel_session=abc',
                'X-Dashboard-Parameters' => '{"region":"HACK"}',
                'X-Forwarded-For' => '1.2.3.4',
            ],
            $this->user(),
        );

        $echo = json_decode($response->body, true);
        self::assertSame(200, $response->status);
        self::assertSame('POST', $echo['method']);
        self::assertSame('/api/v1/embed/dashboard', $echo['path']);
        self::assertSame('$top=10&$skip=0&$count=true', $echo['query']);
        self::assertSame('{"name":"x"}', $echo['body']);
        self::assertSame('tok-1', $echo['token']);
        self::assertSame('SALES', $echo['headers']['x-dashboard-module']);
        self::assertSame('application/json', $echo['headers']['content-type']);
        self::assertSame('{"region":"LK"}', $echo['headers']['x-dashboard-parameters']);
        self::assertSame('Bearer tok-1', $echo['headers']['authorization']);
        self::assertArrayNotHasKey('cookie', $echo['headers']);
        self::assertArrayNotHasKey('x-forwarded-for', $echo['headers']);
    }

    public function test_returns_only_content_type_and_disposition_and_keeps_binary_body(): void
    {
        $response = $this->connection()->proxy()->handle('GET', 'dashboard/exports/job-1/download', '', null, [], $this->user());

        self::assertSame(200, $response->status);
        self::assertSame("PK\x03\x04\x00\xFF\x00binary", $response->body);
        self::assertSame([
            'Content-Type' => 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
            'Content-Disposition' => 'attachment; filename="sales.xlsx"',
        ], $response->headers);
    }

    public function test_dashboard_errors_pass_through_with_status(): void
    {
        $response = $this->connection()->proxy()->handle('GET', 'dashboard/missing', '', null, [], $this->user());

        self::assertSame(404, $response->status);
        self::assertSame('Dashboard not found.', json_decode($response->body, true)['title']);
    }

    public function test_no_user_is_unauthorized_without_calling_dashboard(): void
    {
        $response = $this->connection()->proxy()->handle('GET', 'config', '', null, [], null);

        self::assertSame(401, $response->status);
        self::assertSame([], $this->server->requests());
    }

    public function test_rejects_path_escape_and_token_endpoint(): void
    {
        $proxy = $this->connection()->proxy();

        foreach (['../health', 'dashboard/%2e%2e/%2e%2e/token', 'dashboard/..%2Ftoken', 'token', 'a\\b'] as $path) {
            self::assertSame(400, $proxy->handle('GET', $path, '', null, [], $this->user())->status, $path);
        }
        self::assertSame(405, $proxy->handle('TRACE', 'config', '', null, [], $this->user())->status);
        self::assertSame([], $this->server->requests());
    }

    public function test_unreachable_service_is_bad_gateway(): void
    {
        $proxy = $this->connection(['url' => 'http://127.0.0.1:1', 'timeout_seconds' => 2])->proxy();

        self::assertSame(502, $proxy->handle('GET', 'config', '', null, [], $this->user())->status);
    }
}
