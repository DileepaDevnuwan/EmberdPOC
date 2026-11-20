<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Laravel;

use Illuminate\Auth\AuthenticationException;
use Illuminate\Contracts\Cache\Factory as CacheFactory;
use Illuminate\Contracts\Foundation\Application;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Route;
use Illuminate\Support\ServiceProvider;
use Osos\DashboardHost\Config;
use Osos\DashboardHost\DashboardConnection;
use Osos\DashboardHost\DashboardProxy;
use Osos\DashboardHost\OsosDashboardClient;

final class OsosDashboardServiceProvider extends ServiceProvider
{
    public function register(): void
    {
        $this->mergeConfigFrom(__DIR__ . '/../../config/osos-dashboard.php', 'osos-dashboard');

        $this->app->singleton(Config::class, static fn (Application $app): Config => Config::fromArray($app['config']->get('osos-dashboard', [])));

        $this->app->singleton(DashboardConnection::class, static fn (Application $app): DashboardConnection => new DashboardConnection(
            $app->make(Config::class),
            new LaravelTokenCache($app->make(CacheFactory::class)->store($app['config']->get('osos-dashboard.cache_store'))),
        ));

        $this->app->bind(DashboardProxy::class, static fn (Application $app): DashboardProxy => $app->make(DashboardConnection::class)->proxy());

        $this->app->bind(OsosDashboardClient::class, static function (Application $app): OsosDashboardClient {
            $user = $app->make(DashboardUserResolver::class)->resolve($app->make(Request::class));
            if ($user === null) {
                throw new AuthenticationException();
            }

            return $app->make(DashboardConnection::class)->client($user);
        });

        $resolver = $this->app['config']->get('osos-dashboard.user_resolver');
        if (is_string($resolver) && $resolver !== '' && !$this->app->bound(DashboardUserResolver::class)) {
            $this->app->bind(DashboardUserResolver::class, $resolver);
        }
    }

    public function boot(): void
    {
        if ($this->app->runningInConsole()) {
            $this->publishes([
                __DIR__ . '/../../config/osos-dashboard.php' => $this->app->configPath('osos-dashboard.php'),
            ], 'osos-dashboard-config');
        }

        if ($this->app['config']->get('osos-dashboard.route.enabled', true) && !$this->app->routesAreCached()) {
            Route::middleware($this->app['config']->get('osos-dashboard.route.middleware', ['web', 'auth']))
                ->prefix(trim((string) $this->app['config']->get('osos-dashboard.route.prefix'), '/'))
                ->group(__DIR__ . '/../../routes/osos-dashboard.php');
        }
    }
}
