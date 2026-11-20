<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum FieldUsageType: int
{
    case Metric = 0;
    case Dimension = 1;
    case Both = 2;
}
