<?php

return [

    'url' => env('OSOS_DASHBOARD_URL'),

    'client_id' => env('OSOS_DASHBOARD_CLIENT_ID'),

    'client_secret' => env('OSOS_DASHBOARD_CLIENT_SECRET'),

    'parameters' => env('OSOS_DASHBOARD_PARAMETERS', []),

    'refresh_seconds' => (int) env('OSOS_DASHBOARD_REFRESH_SECONDS', 60),

    'timeout_seconds' => (int) env('OSOS_DASHBOARD_TIMEOUT_SECONDS', 30),

    'ca_bundle' => env('OSOS_DASHBOARD_CA_BUNDLE'),

    'cache_store' => env('OSOS_DASHBOARD_CACHE_STORE'),

    'user_resolver' => null,

    'route' => [
        'enabled' => true,
        'prefix' => env('OSOS_DASHBOARD_ROUTE_PREFIX', 'osos-dashboard/api/v1/embed'),
        'middleware' => ['web', 'auth'],
    ],

];
