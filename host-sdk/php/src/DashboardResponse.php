<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Http\HttpResponse;

final class DashboardResponse
{
    public function __construct(
        public readonly int $status,
        public readonly mixed $data,
        public readonly HttpResponse $raw,
    ) {
    }

    public static function from(HttpResponse $response): self
    {
        return new self($response->status, $response->decode(), $response);
    }

    public function ok(): bool
    {
        return $this->status >= 200 && $this->status < 300;
    }

    /**
     * @return list<array<string, mixed>>
     */
    public function items(): array
    {
        return is_array($this->data) && isset($this->data['items']) && is_array($this->data['items'])
            ? array_values($this->data['items'])
            : [];
    }

    public function count(): ?int
    {
        return is_array($this->data) && isset($this->data['count']) ? (int) $this->data['count'] : null;
    }
}
