<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Http;

final class HttpResponse
{
    /**
     * @param array<string, string> $headers lower-case header name => value
     */
    public function __construct(
        public readonly int $status,
        public readonly array $headers,
        public readonly string $body,
    ) {
    }

    public static function json(int $status, array $payload): self
    {
        return new self(
            $status,
            ['content-type' => 'application/json; charset=utf-8'],
            json_encode($payload, JSON_THROW_ON_ERROR | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE),
        );
    }

    public function header(string $name): ?string
    {
        return $this->headers[strtolower($name)] ?? null;
    }

    public function decode(): mixed
    {
        if ($this->body === '' || !str_contains((string) $this->header('content-type'), 'json')) {
            return null;
        }

        return json_decode($this->body, true);
    }
}
