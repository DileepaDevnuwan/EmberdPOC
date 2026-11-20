<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use InvalidArgumentException;
use Osos\DashboardHost\Http\HttpResponse;

final class PlainPhpProxy
{
    /**
     * @param callable(): ?DashboardUser $resolveUser
     */
    public static function run(DashboardProxy $proxy, callable $resolveUser): void
    {
        $uriPath = (string) parse_url((string) ($_SERVER['REQUEST_URI'] ?? '/'), PHP_URL_PATH);
        $position = strpos($uriPath, DashboardConnection::EMBED_PREFIX);

        if ($position === false) {
            self::emit(HttpResponse::json(404, ['error' => 'Not found.']));

            return;
        }

        try {
            $user = $resolveUser();
        } catch (InvalidArgumentException $exception) {
            self::emit(HttpResponse::json(400, ['error' => $exception->getMessage()]));

            return;
        }

        self::emit($proxy->handle(
            (string) ($_SERVER['REQUEST_METHOD'] ?? 'GET'),
            substr($uriPath, $position + strlen(DashboardConnection::EMBED_PREFIX)),
            (string) ($_SERVER['QUERY_STRING'] ?? ''),
            (string) file_get_contents('php://input'),
            self::requestHeaders(),
            $user,
        ));
    }

    public static function emit(HttpResponse $response): void
    {
        http_response_code($response->status);
        foreach ($response->headers as $name => $value) {
            header($name . ': ' . $value);
        }
        echo $response->body;
    }

    /**
     * @return array<string, string>
     */
    private static function requestHeaders(): array
    {
        $headers = [];
        foreach ($_SERVER as $name => $value) {
            if (str_starts_with((string) $name, 'HTTP_')) {
                $headers[str_replace('_', '-', substr((string) $name, 5))] = (string) $value;
            }
        }
        if (isset($_SERVER['CONTENT_TYPE'])) {
            $headers['CONTENT-TYPE'] = (string) $_SERVER['CONTENT_TYPE'];
        }

        return $headers;
    }
}
