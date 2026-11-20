<?php

declare(strict_types=1);

use Illuminate\Support\Facades\Route;
use Osos\DashboardHost\Laravel\ProxyController;

Route::match(['GET', 'POST', 'PUT', 'PATCH', 'DELETE'], '{path}', ProxyController::class)
    ->where('path', '.*')
    ->name('osos-dashboard.proxy');
