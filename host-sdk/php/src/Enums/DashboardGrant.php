<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

use InvalidArgumentException;

final class DashboardGrant
{
    public const VIEW_ONLY = '100000';
    public const VIEW_EXPORT = '100010';
    public const ALL = '111111';
    public const NONE = '000000';

    public const VIEW = 0;
    public const EDIT = 1;
    public const DELETE = 2;
    public const SHARE = 3;
    public const EXPORT = 4;
    public const CLONE = 5;

    public static function of(
        bool $view = true,
        bool $edit = false,
        bool $delete = false,
        bool $share = false,
        bool $export = false,
        bool $clone = false,
    ): string {
        return implode('', array_map(static fn (bool $bit): string => $bit ? '1' : '0', [$view, $edit, $delete, $share, $export, $clone]));
    }

    public static function allows(string $grant, int $position): bool
    {
        self::assertValid($grant);

        return $grant[$position] === '1';
    }

    public static function assertValid(string $grant): string
    {
        if (!preg_match('/^[01]{6}$/', $grant)) {
            throw new InvalidArgumentException('A dashboard grant is exactly 6 characters of 0 or 1 (View, Edit, Delete, Share, Export, Clone).');
        }

        return $grant;
    }
}
