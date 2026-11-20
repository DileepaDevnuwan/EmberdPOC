<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DashboardPublishState: int
{
    case Draft = 0;
    case Published = 1;
}
