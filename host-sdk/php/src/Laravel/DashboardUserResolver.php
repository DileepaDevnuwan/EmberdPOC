<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Laravel;

use Illuminate\Http\Request;
use Osos\DashboardHost\DashboardUser;

interface DashboardUserResolver
{
    public function resolve(Request $request): ?DashboardUser;
}
