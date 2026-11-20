<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DatasetAccessLevel: int
{
    case Use = 0;
    case Manage = 1;
    case Owner = 2;
}
