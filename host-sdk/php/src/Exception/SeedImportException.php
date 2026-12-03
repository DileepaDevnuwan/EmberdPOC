<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Exception;

use Osos\DashboardHost\Http\HttpResponse;
use RuntimeException;

final class SeedImportException extends RuntimeException
{
    /**
     * @param list<string> $errors
     */
    public function __construct(
        public readonly int $status,
        public readonly array $errors,
        public readonly HttpResponse $response,
    ) {
        parent::__construct(
            $errors === []
                ? 'The seed package import failed with status ' . $status . '.'
                : 'The seed package import failed with status ' . $status . ': ' . implode(' ', $errors)
        );
    }
}
