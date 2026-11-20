<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Cache\InMemoryTokenCache;
use Osos\DashboardHost\Cache\SessionTokenCache;
use Osos\DashboardHost\Cache\TokenCache;
use Osos\DashboardHost\Exception\InvalidPathException;
use Osos\DashboardHost\Exception\TokenRequestException;
use Osos\DashboardHost\Exception\TransportException;
use Osos\DashboardHost\Http\CurlTransport;
use Osos\DashboardHost\Http\HttpResponse;
use Osos\DashboardHost\Http\HttpTransport;

final class DashboardConnection
{
    public const EMBED_PREFIX = '/api/v1/embed/';

    private const FORWARDED_HEADERS = [
        'content-type' => 'Content-Type',
        'accept' => 'Accept',
        'accept-language' => 'Accept-Language',
        'x-dashboard-module' => 'X-Dashboard-Module',
    ];

    private readonly HttpTransport $transport;
    private readonly TokenService $tokens;

    public function __construct(
        private readonly Config $config,
        ?TokenCache $cache = null,
        ?HttpTransport $transport = null,
    ) {
        $this->transport = $transport ?? new CurlTransport($config->timeoutSeconds, $config->caBundle);
        $cache ??= session_status() === PHP_SESSION_ACTIVE ? new SessionTokenCache() : new InMemoryTokenCache();
        $this->tokens = new TokenService($config, $this->transport, $cache);
    }

    public function tokens(): TokenService
    {
        return $this->tokens;
    }

    public function client(DashboardUser $user, ?string $moduleCode = null): OsosDashboardClient
    {
        return new OsosDashboardClient($this, $user, $moduleCode);
    }

    public function proxy(): DashboardProxy
    {
        return new DashboardProxy($this);
    }

    /**
     * @param array<string, string|list<string>> $headers
     *
     * @throws InvalidPathException
     * @throws TransportException
     */
    public function send(
        DashboardUser $user,
        string $method,
        string $path,
        string $query = '',
        ?string $body = null,
        array $headers = [],
    ): HttpResponse {
        $url = $this->config->baseUrl . self::EMBED_PREFIX . self::normalizePath($path);
        $query = ltrim($query, '?');
        if ($query !== '') {
            $url .= '?' . $query;
        }

        $forward = $this->forwardHeaders($headers);
        if ($body === null || $body === '') {
            $body = null;
            unset($forward['Content-Type']);
        }

        try {
            $response = $this->transport->send($method, $url, $forward + $this->authHeaders($user), $body);
            if ($response->status === 401) {
                $this->tokens->forget($user);
                $response = $this->transport->send($method, $url, $forward + $this->authHeaders($user), $body);
            }
        } catch (TokenRequestException $exception) {
            return $exception->response;
        }

        return $response;
    }

    public static function normalizePath(string $path): string
    {
        $path = trim($path, '/');
        if ($path === '' || str_contains($path, '\\') || strpbrk($path, "?#\0\r\n") !== false) {
            throw new InvalidPathException('Invalid Dashboard path.');
        }
        foreach (explode('/', $path) as $segment) {
            $decoded = rawurldecode($segment);
            if ($segment === '' || $decoded === '.' || $decoded === '..' || str_contains($decoded, '/') || str_contains($decoded, '\\')) {
                throw new InvalidPathException('Invalid Dashboard path.');
            }
        }
        if (strtolower($path) === 'token') {
            throw new InvalidPathException('The token endpoint is not available through the proxy.');
        }

        return $path;
    }

    /**
     * @param array<string, scalar|\BackedEnum|list<scalar|\BackedEnum>|null> $query list values repeat the key
     */
    public static function buildQuery(array $query): string
    {
        $pairs = [];
        foreach ($query as $name => $values) {
            $key = str_replace('%24', '$', rawurlencode((string) $name));
            foreach (is_array($values) ? $values : [$values] as $value) {
                if ($value === null) {
                    continue;
                }
                if ($value instanceof \BackedEnum) {
                    $value = $value->value;
                }
                if (is_bool($value)) {
                    $value = $value ? 'true' : 'false';
                }
                $pairs[] = $key . '=' . rawurlencode((string) $value);
            }
        }

        return implode('&', $pairs);
    }

    /**
     * @param array<string, string|list<string>> $headers
     *
     * @return array<string, string>
     */
    private function forwardHeaders(array $headers): array
    {
        $forward = [];
        foreach ($headers as $name => $value) {
            $canonical = self::FORWARDED_HEADERS[strtolower((string) $name)] ?? null;
            if ($canonical === null) {
                continue;
            }
            $value = is_array($value) ? implode(', ', $value) : (string) $value;
            if ($value !== '' && strpbrk($value, "\r\n") === false) {
                $forward[$canonical] = $value;
            }
        }

        $parameters = $this->config->parametersHeader();
        if ($parameters !== null) {
            $forward['X-Dashboard-Parameters'] = $parameters;
        }

        return $forward;
    }

    /**
     * @return array<string, string>
     */
    private function authHeaders(DashboardUser $user): array
    {
        return ['Authorization' => 'Bearer ' . $this->tokens->token($user)];
    }
}
