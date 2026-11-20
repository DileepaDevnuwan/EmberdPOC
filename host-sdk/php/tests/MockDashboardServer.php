<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use RuntimeException;

final class MockDashboardServer
{
    private static ?self $instance = null;

    /** @var resource */
    private $process;

    private function __construct(public readonly string $baseUrl, private readonly string $stateFile, $process)
    {
        $this->process = $process;
    }

    public static function instance(): self
    {
        if (self::$instance !== null) {
            return self::$instance;
        }

        $socket = stream_socket_server('tcp://127.0.0.1:0');
        $port = (int) substr((string) stream_socket_get_name($socket, false), strrpos((string) stream_socket_get_name($socket, false), ':') + 1);
        fclose($socket);

        $stateFile = tempnam(sys_get_temp_dir(), 'osos-mock-');
        $env = getenv();
        $env['MOCK_STATE_FILE'] = $stateFile;
        $null = PHP_OS_FAMILY === 'Windows' ? 'NUL' : '/dev/null';
        $process = proc_open(
            [PHP_BINARY, '-S', '127.0.0.1:' . $port, __DIR__ . '/Fixtures/mock-dashboard.php'],
            [0 => ['file', $null, 'r'], 1 => ['file', $null, 'w'], 2 => ['file', $null, 'w']],
            $pipes,
            __DIR__ . '/Fixtures',
            $env,
        );
        if (!is_resource($process)) {
            throw new RuntimeException('Could not start the mock Dashboard server.');
        }

        $baseUrl = 'http://127.0.0.1:' . $port;
        for ($attempt = 0; $attempt < 50; $attempt++) {
            $connection = @fsockopen('127.0.0.1', $port, $errno, $error, 0.2);
            if ($connection !== false) {
                fclose($connection);
                break;
            }
            usleep(100_000);
        }

        self::$instance = new self($baseUrl, $stateFile, $process);
        register_shutdown_function(static function (): void {
            self::$instance?->stop();
        });

        return self::$instance;
    }

    public function reset(array $settings = []): void
    {
        $this->call('/__mock/configure', array_merge(
            ['tokensIssued' => 0, 'tokenTtl' => 3600, 'revoked' => [], 'rejectAll' => false, 'requests' => []],
            $settings,
        ));
    }

    public function configure(array $settings): void
    {
        $this->call('/__mock/configure', $settings);
    }

    public function state(): array
    {
        return $this->call('/__mock/state', null);
    }

    /**
     * @return list<array{method: string, uri: string, headers: array<string, string>, body: string}>
     */
    public function requests(): array
    {
        return $this->state()['requests'];
    }

    public function stop(): void
    {
        if (is_resource($this->process)) {
            proc_terminate($this->process);
            proc_close($this->process);
        }
        @unlink($this->stateFile);
        self::$instance = null;
    }

    private function call(string $path, ?array $payload): array
    {
        $context = stream_context_create(['http' => [
            'method' => $payload === null ? 'GET' : 'POST',
            'header' => 'Content-Type: application/json',
            'content' => $payload === null ? '' : json_encode($payload),
            'ignore_errors' => true,
        ]]);

        return json_decode((string) file_get_contents($this->baseUrl . $path, false, $context), true);
    }
}
