<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DataSourceSslMode: int
{
    case Preferred = 0;
    case Required = 1;
    case Disabled = 2;
}
