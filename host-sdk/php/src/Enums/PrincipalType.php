<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum PrincipalType: int
{
    case User = 0;
    case Role = 1;
}
