<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum ConnectorType: int
{
    case PostgreSql = 0;
    case SqlServer = 1;
    case MySql = 2;
}
