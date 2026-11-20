<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DataSourceStatus: int
{
    case Untested = 0;
    case Connected = 1;
    case Failed = 2;
}
