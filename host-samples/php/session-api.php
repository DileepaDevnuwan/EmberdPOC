<?php

declare(strict_types=1);

/*
 * The host's own session: who is signed in, the demo user switch, and the host's roles and users.
 * Returns null when the path is not one of these endpoints.
 */
function sessionApi(string $method, string $path): ?bool
{
    if ($method === 'GET' && $path === '/my-api/host') {
        return json(200, [
            'name' => 'PHP host (plain PHP ' . PHP_VERSION . ')',
            'tenant' => POC_TENANT,
            'dashboardUrl' => getenv('OSOS_DASHBOARD_URL'),
            'user' => describeUser(currentUser()),
            'users' => array_values(array_map('describeUser', demoUsers())),
        ]);
    }

    // Signs in as another demo user. The next Dashboard call gets a token with that user's roles.
    if ($method === 'POST' && $path === '/my-api/session/user') {
        $user = demoUsers()[(string) (requestBody()['userId'] ?? '')] ?? null;
        if ($user === null) {
            return json(400, ['message' => 'Unknown demo user.']);
        }
        $_SESSION['poc_user_id'] = $user->id;
        return json(200, describeUser($user));
    }

    // Roles and users offered on the Access page and in the data connection permissions. Ids match the token.
    if ($method === 'GET' && $path === '/my-api/roles-and-users') {
        return json(200, [
            'roles' => array_map(static fn (string $role): array => ['id' => $role, 'name' => $role], POC_ROLES),
            'users' => array_values(array_map(
                static fn ($user): array => ['id' => $user->id, 'name' => $user->fullName, 'email' => $user->email],
                demoUsers(),
            )),
        ]);
    }

    return null;
}
