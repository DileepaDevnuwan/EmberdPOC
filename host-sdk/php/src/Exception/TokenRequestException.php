<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Exception;

use Osos\DashboardHost\Http\HttpResponse;
use RuntimeException;

final class TokenRequestException extends RuntimeException
{
    public function __construct(public readonly HttpResponse $response)
    {
        parent::__construct('The Dashboard token request failed with status ' . $response->status . '.');
    }
}
