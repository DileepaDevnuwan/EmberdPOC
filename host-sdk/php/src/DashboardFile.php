<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use Osos\DashboardHost\Http\HttpResponse;

final class DashboardFile
{
    public function __construct(
        public readonly int $status,
        public readonly string $body,
        public readonly ?string $contentType,
        public readonly ?string $fileName,
        public readonly HttpResponse $raw,
    ) {
    }

    public static function from(HttpResponse $response): self
    {
        return new self(
            $response->status,
            $response->body,
            $response->header('content-type'),
            self::parseFileName($response->header('content-disposition')),
            $response,
        );
    }

    public function ok(): bool
    {
        return $this->status >= 200 && $this->status < 300;
    }

    public function error(): mixed
    {
        return $this->ok() ? null : $this->raw->decode();
    }

    public function saveTo(string $path): int
    {
        return (int) file_put_contents($path, $this->body);
    }

    public static function parseFileName(?string $disposition): ?string
    {
        if ($disposition === null || $disposition === '') {
            return null;
        }
        if (preg_match('/filename\*\s*=\s*[^\']*\'[^\']*\'([^;]+)/i', $disposition, $match)) {
            return self::safeName(rawurldecode(trim($match[1], " \t\"")));
        }
        if (preg_match('/filename\s*=\s*"([^"]*)"/i', $disposition, $match) || preg_match('/filename\s*=\s*([^;]+)/i', $disposition, $match)) {
            return self::safeName(trim($match[1]));
        }

        return null;
    }

    private static function safeName(string $name): ?string
    {
        $name = basename(str_replace('\\', '/', $name));

        return $name === '' || $name === '.' || $name === '..' ? null : $name;
    }
}
