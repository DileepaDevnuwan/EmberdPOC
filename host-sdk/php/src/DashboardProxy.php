<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Exception\InvalidPathException;
use Osos\DashboardHost\Exception\TransportException;
use Osos\DashboardHost\Http\HttpResponse;

final class DashboardProxy
{
    private const METHODS = ['GET', 'POST', 'PUT', 'DELETE', 'PATCH'];

    private const RETURNED_HEADERS = [
        'content-type' => 'Content-Type',
        'content-disposition' => 'Content-Disposition',
    ];

    public function __construct(private readonly DashboardConnection $connection)
    {
    }

    /**
     * @param string|array<string, scalar|null> $query raw query string (preferred, keeps OData names) or name => value
     * @param array<string, string|list<string>> $headers the browser request headers
     */
    public function handle(
        string $method,
        string $path,
        string|array $query,
        ?string $body,
        array $headers,
        ?DashboardUser $user,
    ): HttpResponse {
        if ($user === null) {
            return HttpResponse::json(401, ['error' => 'Not signed in.']);
        }

        $method = strtoupper($method);
        if (!in_array($method, self::METHODS, true)) {
            return HttpResponse::json(405, ['error' => 'Method not allowed.']);
        }

        $query = is_array($query) ? DashboardConnection::buildQuery($query) : $query;

        try {
            $response = $this->connection->send($user, $method, $path, $query, $body, $headers);
        } catch (InvalidPathException $exception) {
            return HttpResponse::json(400, ['error' => $exception->getMessage()]);
        } catch (TransportException) {
            return HttpResponse::json(502, ['error' => 'The Dashboard service could not be reached.']);
        }

        $returned = [];
        foreach (self::RETURNED_HEADERS as $name => $canonical) {
            $value = $response->header($name);
            if ($value !== null) {
                $returned[$canonical] = $value;
            }
        }

        return new HttpResponse($response->status, $returned, $response->body);
    }
}
