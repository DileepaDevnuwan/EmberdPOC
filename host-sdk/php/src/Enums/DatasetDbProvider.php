<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DatasetDbProvider: int
{
    case PostgreSQL = 0;
    case SqlServer = 1;
    case MySql = 2;
}
