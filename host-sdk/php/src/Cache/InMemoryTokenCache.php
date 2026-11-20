<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Cache;

final class InMemoryTokenCache implements TokenCache
{
    /** @var array<string, array{token: string, expiresAt: int}> */
    private array $entries = [];

    public function get(string $key): ?array
    {
        return $this->entries[$key] ?? null;
    }

    public function set(string $key, string $token, int $expiresAt): void
    {
        $this->entries[$key] = ['token' => $token, 'expiresAt' => $expiresAt];
    }

    public function delete(string $key): void
    {
        unset($this->entries[$key]);
    }
}
