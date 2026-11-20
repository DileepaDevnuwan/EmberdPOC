<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use DateTimeImmutable;
use Exception;
use Osos\DashboardHost\Cache\TokenCache;
use Osos\DashboardHost\Exception\TokenRequestException;
use Osos\DashboardHost\Http\HttpResponse;
use Osos\DashboardHost\Http\HttpTransport;

final class TokenService
{
    private ?string $lastWarning = null;

    public function __construct(
        private readonly Config $config,
        private readonly HttpTransport $transport,
        private readonly TokenCache $cache,
    ) {
    }

    public function token(DashboardUser $user): string
    {
        $key = $this->cacheKey($user);
        $cached = $this->cache->get($key);
        if ($cached !== null && $cached['expiresAt'] - $this->config->refreshSeconds > time()) {
            return $cached['token'];
        }

        $issued = $this->requestToken($user);
        $this->cache->set($key, $issued['token'], $issued['expiresAt']);

        return $issued['token'];
    }

    public function forget(DashboardUser $user): void
    {
        $this->cache->delete($this->cacheKey($user));
    }

    public function lastWarning(): ?string
    {
        return $this->lastWarning;
    }

    /**
     * @param array<string, scalar|null> $parameters
     */
    public function issue(DashboardUser $user, array $parameters = []): HttpResponse
    {
        $payload = [
            'clientId' => $this->config->clientId,
            'clientSecret' => $this->config->clientSecret(),
            'user' => $user->toTokenUser(),
        ];
        if ($parameters !== []) {
            $payload['parameters'] = $parameters;
        }
        if ($user->tenantId !== null) {
            $payload['tenantId'] = $user->tenantId;
        }

        $body = json_encode($payload, JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        unset($payload);

        return $this->transport->send(
            'POST',
            $this->config->baseUrl . DashboardConnection::EMBED_PREFIX . 'token',
            ['Content-Type' => 'application/json', 'Accept' => 'application/json'],
            $body,
        );
    }

    /**
     * @return array{token: string, expiresAt: int}
     */
    private function requestToken(DashboardUser $user): array
    {
        $response = $this->issue($user);

        if ($response->status !== 200) {
            throw new TokenRequestException($response);
        }

        $data = json_decode($response->body, true);
        if (!is_array($data) || !isset($data['token']) || !is_string($data['token']) || $data['token'] === '') {
            throw new TokenRequestException(HttpResponse::json(502, ['error' => 'The Dashboard service returned no token.']));
        }

        $this->lastWarning = isset($data['warning']) && is_string($data['warning']) ? $data['warning'] : null;

        return ['token' => $data['token'], 'expiresAt' => $this->expiresAt($data['expiresAt'] ?? null)];
    }

    private function expiresAt(mixed $value): int
    {
        if (is_string($value) && $value !== '') {
            try {
                return (new DateTimeImmutable($value))->getTimestamp();
            } catch (Exception) {
            }
        }

        return time() + $this->config->refreshSeconds + 60;
    }

    private function cacheKey(DashboardUser $user): string
    {
        return 'osos-dashboard-token:' . hash(
            'sha256',
            implode("\n", [$this->config->baseUrl, $this->config->clientId, $user->tenantId ?? '', $user->id, $user->fingerprint()]),
        );
    }
}
