<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Laravel;

use Illuminate\Contracts\Cache\Repository;
use Osos\DashboardHost\Cache\TokenCache;

final class LaravelTokenCache implements TokenCache
{
    public function __construct(private readonly Repository $cache)
    {
    }

    public function get(string $key): ?array
    {
        $entry = $this->cache->get($key);

        return is_array($entry) && isset($entry['token'], $entry['expiresAt'])
            ? ['token' => (string) $entry['token'], 'expiresAt' => (int) $entry['expiresAt']]
            : null;
    }

    public function set(string $key, string $token, int $expiresAt): void
    {
        $ttl = $expiresAt - time();
        if ($ttl > 0) {
            $this->cache->put($key, ['token' => $token, 'expiresAt' => $expiresAt], $ttl);
        }
    }

    public function delete(string $key): void
    {
        $this->cache->forget($key);
    }
}
