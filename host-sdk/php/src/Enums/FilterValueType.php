<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum FilterValueType: int
{
    case String = 0;
    case Number = 1;
    case Boolean = 2;
    case Period = 3;
    case Dropdown = 4;
}
