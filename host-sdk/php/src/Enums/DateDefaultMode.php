<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DateDefaultMode: int
{
    case None = 0;
    case Today = 1;
    case RelativeRange = 2;
    case Offset = 3;
    case CustomFixed = 4;
}
