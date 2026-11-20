<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DataSourceType: int
{
    case OwnDataset = 0;
    case DirectSql = 1;
    case ApiEndpoint = 2;
    case CustomFile = 3;
}
