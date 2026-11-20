<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum DataShape: int
{
    case Xy = 0;
    case Slice = 1;
    case Series = 2;
    case Scatter = 3;
    case Radar = 4;
    case Heatmap = 5;
    case Tree = 6;
    case Sankey = 7;
    case Ohlc = 8;
    case Geo = 9;
    case Table = 10;
}
