<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Laravel;

use Illuminate\Http\Request;
use InvalidArgumentException;
use Illuminate\Http\Response;
use Osos\DashboardHost\DashboardProxy;

final class ProxyController
{
    public function __invoke(Request $request, DashboardProxy $proxy, DashboardUserResolver $resolver, string $path = ''): Response
    {
        try {
            $user = $resolver->resolve($request);
        } catch (InvalidArgumentException $exception) {
            return new Response(json_encode(['error' => $exception->getMessage()]), 400, ['Content-Type' => 'application/json']);
        }

        $result = $proxy->handle(
            $request->getMethod(),
            $path,
            (string) $request->server('QUERY_STRING', ''),
            $request->getContent(),
            $request->headers->all(),
            $user,
        );

        return new Response($result->body, $result->status, $result->headers);
    }
}
