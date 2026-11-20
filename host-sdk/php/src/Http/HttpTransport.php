<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Http;

use Osos\DashboardHost\Exception\TransportException;

interface HttpTransport
{
    /**
     * @param array<string, string> $headers
     *
     * @throws TransportException when the Dashboard service cannot be reached
     */
    public function send(string $method, string $url, array $headers, ?string $body): HttpResponse;
}
