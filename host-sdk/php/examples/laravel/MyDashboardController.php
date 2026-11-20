<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Osos\DashboardHost\OsosDashboardClient;

final class MyDashboardController
{
    public function index(Request $request, OsosDashboardClient $client): JsonResponse
    {
        $result = $client->listDashboards(
            top: (int) $request->query('top', 20),
            skip: (int) $request->query('skip', 0),
        );

        return response()->json(['rows' => $result->items(), 'total' => $result->count()], $result->status);
    }

    public function show(string $id, OsosDashboardClient $client): JsonResponse
    {
        $result = $client->getDashboard($id);

        return response()->json($result->data, $result->status);
    }
}
