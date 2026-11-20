<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Enums;

enum Status: int
{
    case Active = 0;
    case Inactive = 1;
    case Removed = 2;
    case Hide = 3;
    case Reject = 4;
    case Ended = 5;
    case Deprecated = 6;
    case Archived = 7;
    case Purged = 8;
    case Draft = 9;
    case Approved = 10;
    case Terminated = 11;
    case Amended = 12;
    case Renewed = 13;
    case Addended = 14;
    case Extended = 15;
    case Superseded = 16;
    case TerminationApproved = 17;
    case AutoCancelled = 18;
    case NotConfigured = 19;
    case Cancelled = 20;
    case Pending = 21;
    case ReferBack = 22;
    case Completed = 23;
    case Linked = 24;
    case Confirmed = 25;
}
