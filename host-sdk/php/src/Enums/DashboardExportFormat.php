<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DashboardExportFormat: int
{
    case Excel = 0;
    case Pdf = 1;
    case Png = 2;
}
