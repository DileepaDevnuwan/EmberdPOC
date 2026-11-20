<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum LimitPolicy: int
{
    case None = 0;
    case TopN = 1;
    case Sample = 2;
    case Paginate = 3;
}
