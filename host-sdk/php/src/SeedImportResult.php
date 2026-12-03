<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Http\HttpResponse;

final class SeedImportResult
{
    /**
     * @param list<array{tenantId: string, status: string, dashboardId: ?string, dataSources: array<string, string>, message: ?string}> $results
     */
    public function __construct(
        public readonly array $results,
        public readonly HttpResponse $raw,
    ) {
    }

    public static function from(HttpResponse $response): self
    {
        $data = $response->decode();
        $results = [];
        foreach (is_array($data) && is_array($data['results'] ?? null) ? $data['results'] : [] as $item) {
            $results[] = [
                'tenantId' => (string) ($item['tenantId'] ?? ''),
                'status' => (string) ($item['status'] ?? ''),
                'dashboardId' => isset($item['dashboardId']) ? (string) $item['dashboardId'] : null,
                'dataSources' => is_array($item['dataSources'] ?? null) ? $item['dataSources'] : [],
                'message' => isset($item['message']) ? (string) $item['message'] : null,
            ];
        }

        return new self($results, $response);
    }

    public function allCreated(): bool
    {
        foreach ($this->results as $result) {
            if ($result['status'] !== 'Created') {
                return false;
            }
        }

        return $this->results !== [];
    }

    /**
     * @return array{tenantId: string, status: string, dashboardId: ?string, dataSources: array<string, string>, message: ?string}|null
     */
    public function forTenant(string $tenantId): ?array
    {
        foreach ($this->results as $result) {
            if ($result['tenantId'] === $tenantId) {
                return $result;
            }
        }

        return null;
    }
}
