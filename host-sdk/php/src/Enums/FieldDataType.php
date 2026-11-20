<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum FieldDataType: int
{
    case String = 0;
    case Number = 1;
    case Boolean = 2;
    case DateTime = 3;
    case Date = 4;
    case Json = 5;
    case Guid = 6;
}
