<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum MetricFormat: int
{
    case Number = 0;
    case Currency = 1;
    case Percent = 2;
    case Days = 3;
    case Ratio = 4;
}
