<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum WidgetMode: int
{
    case Raw = 0;
    case Metric = 1;
}
