<?php

declare(strict_types=1);

namespace App\Dashboard;

use Illuminate\Http\Request;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Laravel\DashboardUserResolver;

final class AppDashboardUserResolver implements DashboardUserResolver
{
    public function resolve(Request $request): ?DashboardUser
    {
        $user = $request->user();
        if ($user === null) {
            return null;
        }

        return new DashboardUser(
            id: (string) $user->id,
            email: (string) $user->email,
            fullName: (string) $user->name,
            roles: $user->roles()->pluck('name')->all(),
            capabilities: $user->is_admin ? ['TenantAdmin'] : ['Viewer'],
            tenantId: (string) $user->tenant_id,
        );
    }
}
