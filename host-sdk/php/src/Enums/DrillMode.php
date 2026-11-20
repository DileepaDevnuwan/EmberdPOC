<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DrillMode: int
{
    case SingleHierarchy = 0;
    case Pivot = 1;
    case MultiAxis = 2;
}
