<?php

declare(strict_types=1);

namespace Osos\DashboardHost\Tests;

use InvalidArgumentException;
use Osos\DashboardHost\DashboardUser;
use Osos\DashboardHost\Enums\DashboardExportStatus;
use Osos\DashboardHost\Enums\DashboardGrant;
use Osos\DashboardHost\Enums\FieldDataType;
use Osos\DashboardHost\Enums\FieldUsageType;
use Osos\DashboardHost\Enums\LimitPolicy;
use Osos\DashboardHost\Enums\Status;
use Osos\DashboardHost\Requests\DatasetRequest;
use Osos\DashboardHost\Requests\ShareRequest;
use PHPUnit\Framework\TestCase;

final class RequestBuildersTest extends TestCase
{
    public function test_enum_values_match_the_catalog(): void
    {
        self::assertSame(25, Status::Confirmed->value);
        self::assertSame(2, DashboardExportStatus::Completed->value);
        self::assertSame(3, LimitPolicy::Paginate->value);
        self::assertSame('1', json_encode(Status::Inactive));
    }

    public function test_grant_strings(): void
    {
        self::assertSame('100010', DashboardGrant::of(export: true));
        self::assertTrue(DashboardGrant::allows('100010', DashboardGrant::EXPORT));
        self::assertFalse(DashboardGrant::allows('100010', DashboardGrant::EDIT));

        $this->expectException(InvalidArgumentException::class);
        ShareRequest::role('Sales', '1');
    }

    public function test_dataset_field_defaults_follow_usage(): void
    {
        $dimension = DatasetRequest::field('Region', FieldDataType::String, FieldUsageType::Dimension);
        $json = DatasetRequest::field('Doc', FieldDataType::Json, FieldUsageType::Dimension);

        self::assertTrue($dimension['xAxis']);
        self::assertFalse($dimension['yAxis']);
        self::assertSame('JSON', $json['dataType']);
    }

    public function test_user_attributes_go_into_the_token_user(): void
    {
        $user = new DashboardUser('u-42', roles: ['Sales'], capabilities: ['Viewer'], attributes: ['regions' => ['GCC', 7]]);

        self::assertSame(['GCC', '7'], $user->toTokenUser()['attributes']['regions']);
        self::assertArrayNotHasKey('attributes', (new DashboardUser('u-1'))->toTokenUser());
    }
}
