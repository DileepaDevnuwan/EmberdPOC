<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Cache;

final class SessionTokenCache implements TokenCache
{
    private const SESSION_KEY = 'osos_dashboard_tokens';

    public function get(string $key): ?array
    {
        $this->ensureSession();
        $entry = $_SESSION[self::SESSION_KEY][$key] ?? null;

        return is_array($entry) && isset($entry['token'], $entry['expiresAt'])
            ? ['token' => (string) $entry['token'], 'expiresAt' => (int) $entry['expiresAt']]
            : null;
    }

    public function set(string $key, string $token, int $expiresAt): void
    {
        $this->ensureSession();
        $_SESSION[self::SESSION_KEY][$key] = ['token' => $token, 'expiresAt' => $expiresAt];
    }

    public function delete(string $key): void
    {
        $this->ensureSession();
        unset($_SESSION[self::SESSION_KEY][$key]);
    }

    private function ensureSession(): void
    {
        if (session_status() === PHP_SESSION_NONE && !headers_sent()) {
            session_start();
        }
        if (session_status() !== PHP_SESSION_ACTIVE) {
            throw new \LogicException('SessionTokenCache needs an active PHP session.');
        }
    }
}
