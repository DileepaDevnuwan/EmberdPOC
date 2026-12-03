<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use InvalidArgumentException;

final class SeedPackage
{
    /**
     * @param array<string, mixed> $data
     */
    private function __construct(
        public readonly string $contents,
        public readonly string $fileName,
        private readonly array $data,
    ) {
    }

    public static function fromFile(string $path): self
    {
        $contents = is_file($path) ? file_get_contents($path) : false;
        if ($contents === false) {
            throw new InvalidArgumentException('The seed package file could not be read.');
        }

        return self::fromContents($contents, basename($path));
    }

    public static function fromContents(string $contents, string $fileName = 'seed-package.json'): self
    {
        $data = json_decode($contents, true);
        if (!is_array($data)) {
            throw new InvalidArgumentException('The seed package is not valid JSON.');
        }

        return new self($contents, $fileName, $data);
    }

    /**
     * @return list<array<string, mixed>>
     */
    public function connections(): array
    {
        $connections = $this->data['connections'] ?? [];

        return is_array($connections) ? array_values(array_filter($connections, 'is_array')) : [];
    }

    /**
     * @return list<string>
     */
    public function connectionKeys(): array
    {
        return array_values(array_map(static fn (array $connection): string => (string) ($connection['key'] ?? ''), $this->connections()));
    }

    /**
     * @return array<string, string> connection key => suggested data source code
     */
    public function connectionCodes(): array
    {
        $codes = [];
        foreach ($this->connections() as $connection) {
            $codes[(string) ($connection['key'] ?? '')] = (string) ($connection['code'] ?? '');
        }

        return $codes;
    }

    /**
     * @return list<array<string, mixed>>
     */
    public function modules(): array
    {
        $modules = $this->data['modules'] ?? [];

        return is_array($modules) ? array_values(array_filter($modules, 'is_array')) : [];
    }
}
