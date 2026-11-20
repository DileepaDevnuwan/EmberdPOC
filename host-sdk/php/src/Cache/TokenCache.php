<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Cache;

interface TokenCache
{
    /**
     * @return array{token: string, expiresAt: int}|null
     */
    public function get(string $key): ?array;

    public function set(string $key, string $token, int $expiresAt): void;

    public function delete(string $key): void;
}
