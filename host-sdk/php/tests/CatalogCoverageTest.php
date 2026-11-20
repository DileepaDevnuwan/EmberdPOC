<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use Osos\DashboardHost\DashboardFile;
use Osos\DashboardHost\OsosDashboardClient;
use PHPUnit\Framework\Attributes\DataProvider;
use ReflectionMethod;
use ReflectionNamedType;
use ReflectionParameter;

final class CatalogCoverageTest extends TestCase
{
    /**
     * @return list<array<string, mixed>>
     */
    public static function catalog(): array
    {
        foreach ([__DIR__ . '/../../catalog/endpoints.json', __DIR__ . '/Fixtures/endpoints.json'] as $file) {
            if (is_file($file)) {
                return json_decode((string) file_get_contents($file), true, 512, JSON_THROW_ON_ERROR);
            }
        }
        self::fail('catalog/endpoints.json not found.');
    }

    /**
     * @return iterable<string, array{array<string, mixed>}>
     */
    public static function endpoints(): iterable
    {
        foreach (self::catalog() as $endpoint) {
            yield $endpoint['name'] => [$endpoint];
        }
    }

    public function test_every_catalog_name_is_a_public_client_method(): void
    {
        $catalog = self::catalog();
        $missing = [];
        foreach ($catalog as $endpoint) {
            if (!method_exists(OsosDashboardClient::class, $endpoint['name']) || !(new ReflectionMethod(OsosDashboardClient::class, $endpoint['name']))->isPublic()) {
                $missing[] = $endpoint['name'];
            }
        }

        self::assertCount(107, $catalog);
        self::assertSame([], $missing, 'Client methods missing for: ' . implode(', ', $missing));
    }

    #[DataProvider('endpoints')]
    public function test_method_calls_the_catalog_route(array $endpoint): void
    {
        $method = new ReflectionMethod(OsosDashboardClient::class, $endpoint['name']);
        $routeValues = [];
        $arguments = [];
        foreach ($method->getParameters() as $parameter) {
            $arguments[$parameter->getName()] = $this->argument($endpoint, $parameter, $routeValues);
        }

        $result = $method->invokeArgs($this->connection()->client($this->user()), $arguments);
        self::assertTrue($result instanceof DashboardFile || $result->ok(), $endpoint['name'] . ' answered ' . $result->status);

        $requests = $this->server->requests();
        $request = end($requests);
        [$path, $query] = array_pad(explode('?', $request['uri'], 2), 2, '');

        $expectedPath = '/api/v1/embed' . preg_replace_callback(
            '/\{(\w+)\}/',
            static fn (array $match): string => rawurlencode($routeValues[$match[1]]),
            $endpoint['path'],
        );
        self::assertSame($endpoint['method'], $request['method'], $endpoint['name']);
        self::assertSame($expectedPath, $path, $endpoint['name']);

        foreach ($endpoint['query'] as $parameter) {
            if ($parameter['required']) {
                self::assertMatchesRegularExpression('/(^|&)' . preg_quote(rawurlencode($parameter['name']), '/') . '=/', $query, $endpoint['name'] . ' query ' . $parameter['name']);
            }
        }

        if ($endpoint['name'] !== 'requestToken') {
            self::assertStringStartsWith('Bearer ', $request['headers']['authorization'] ?? '', $endpoint['name']);
        }
        if ($endpoint['needsModuleHeader']) {
            self::assertSame('MODX', $request['headers']['x-dashboard-module'] ?? null, $endpoint['name'] . ' module header');
        } else {
            self::assertArrayNotHasKey('x-dashboard-module', $request['headers'], $endpoint['name']);
        }

        if ($endpoint['body'] === null) {
            self::assertSame('', $request['body'], $endpoint['name'] . ' sends no body');
        } else {
            self::assertNotSame('', $request['body'], $endpoint['name'] . ' sends a body');
            self::assertSame('application/json', $request['headers']['content-type'] ?? null);
            $decoded = json_decode($request['body'], false);
            if (str_contains((string) $endpoint['body']['type'], '(JSON array)')) {
                self::assertIsArray($decoded, $endpoint['name'] . ' body is a JSON array');
            } else {
                self::assertIsObject($decoded, $endpoint['name'] . ' body is a JSON object');
            }
        }
    }

    /**
     * @param array<string, mixed> $endpoint
     * @param array<string, string> $routeValues
     */
    private function argument(array $endpoint, ReflectionParameter $parameter, array &$routeValues): mixed
    {
        $name = $parameter->getName();
        $routeParams = array_map(static fn (mixed $p): string => is_array($p) ? $p['name'] : $p, $endpoint['routeParams']);

        if (in_array($name, $routeParams, true)) {
            $value = $name === 'principalType' ? 'Role' : 'v ' . $name;
            $routeValues[$name] = $value;

            return $value;
        }
        if ($name === 'moduleCode') {
            return 'MODX';
        }
        foreach ($endpoint['query'] as $query) {
            if ($query['name'] === $name && $query['required']) {
                return match ($query['type']) {
                    'int' => 2,
                    'bool' => true,
                    'uuid[]' => ['11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222'],
                    default => 'q-' . $name,
                };
            }
        }
        if ($parameter->isDefaultValueAvailable()) {
            return $parameter->getDefaultValue();
        }

        $type = $parameter->getType();
        $types = $type instanceof ReflectionNamedType ? [$type->getName()] : array_map(static fn (ReflectionNamedType $t): string => $t->getName(), $type?->getTypes() ?? []);

        return match (true) {
            in_array('string', $types, true) => 'note',
            in_array('int', $types, true) => 1,
            str_contains((string) ($endpoint['body']['type'] ?? ''), '(JSON array)') => [['k' => 'v']],
            default => ['k' => 'v'],
        };
    }
}
