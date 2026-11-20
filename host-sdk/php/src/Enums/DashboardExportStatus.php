<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DashboardExportStatus: int
{
    case Queued = 0;
    case Running = 1;
    case Completed = 2;
    case Failed = 3;
    case Denied = 4;
    case Rejected = 5;
    case Expired = 6;
}
