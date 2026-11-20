<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use InvalidArgumentException;

final class Config
{
    public readonly string $baseUrl;

    /**
     * @param array<string, scalar> $parameters
     */
    public function __construct(
        string $baseUrl,
        public readonly string $clientId,
        #[\SensitiveParameter] private readonly string $clientSecret,
        public readonly array $parameters = [],
        public readonly int $refreshSeconds = 60,
        public readonly int $timeoutSeconds = 30,
        public readonly ?string $caBundle = null,
    ) {
        if (!preg_match('#^https?://#i', $baseUrl)) {
            throw new InvalidArgumentException('The Dashboard base URL must start with http:// or https://.');
        }
        if ($clientId === '' || $clientSecret === '') {
            throw new InvalidArgumentException('The Dashboard client id and client secret are required.');
        }
        $this->baseUrl = rtrim($baseUrl, '/');
    }

    /**
     * @param array<string, mixed> $values
     */
    public static function fromArray(array $values): self
    {
        $parameters = $values['parameters'] ?? [];
        if (is_string($parameters)) {
            $parameters = $parameters === '' ? [] : json_decode($parameters, true, 16, JSON_THROW_ON_ERROR);
        }

        return new self(
            (string) ($values['url'] ?? ''),
            (string) ($values['client_id'] ?? ''),
            (string) ($values['client_secret'] ?? ''),
            is_array($parameters) ? $parameters : [],
            (int) ($values['refresh_seconds'] ?? 60),
            (int) ($values['timeout_seconds'] ?? 30),
            isset($values['ca_bundle']) && $values['ca_bundle'] !== '' ? (string) $values['ca_bundle'] : null,
        );
    }

    public static function fromEnvironment(): self
    {
        $read = static function (string $name): ?string {
            $value = $_ENV[$name] ?? $_SERVER[$name] ?? getenv($name);

            return $value === false || $value === null ? null : (string) $value;
        };

        return self::fromArray([
            'url' => $read('OSOS_DASHBOARD_URL'),
            'client_id' => $read('OSOS_DASHBOARD_CLIENT_ID'),
            'client_secret' => $read('OSOS_DASHBOARD_CLIENT_SECRET'),
            'parameters' => $read('OSOS_DASHBOARD_PARAMETERS') ?? [],
            'refresh_seconds' => $read('OSOS_DASHBOARD_REFRESH_SECONDS') ?? 60,
            'timeout_seconds' => $read('OSOS_DASHBOARD_TIMEOUT_SECONDS') ?? 30,
            'ca_bundle' => $read('OSOS_DASHBOARD_CA_BUNDLE'),
        ]);
    }

    public function clientSecret(): string
    {
        return $this->clientSecret;
    }

    public function parametersHeader(): ?string
    {
        if ($this->parameters === []) {
            return null;
        }

        return json_encode($this->parameters, JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    }

    /**
     * @return array<string, mixed>
     */
    public function __debugInfo(): array
    {
        return [
            'baseUrl' => $this->baseUrl,
            'clientId' => $this->clientId,
            'clientSecret' => '***',
            'parameters' => $this->parameters,
            'refreshSeconds' => $this->refreshSeconds,
            'timeoutSeconds' => $this->timeoutSeconds,
            'caBundle' => $this->caBundle,
        ];
    }

    /**
     * @return array<string, mixed>
     */
    public function __serialize(): array
    {
        throw new \LogicException('The Dashboard config holds the client secret and cannot be serialized.');
    }
}
