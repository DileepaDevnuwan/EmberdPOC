<?php

declare(strict_types=1);

namespace Osos\DashboardHost;

use InvalidArgumentException;

final class DashboardUser
{
    /**
     * @param list<string> $roles product role names; role grants match them exactly (case-sensitive)
     * @param list<string> $capabilities Viewer, Builder, DatasetAdmin, ConnectionAdmin, TenantAdmin (not hierarchical)
     * @param array<string, list<string>> $attributes row-rule attribute values, e.g. ['regions' => ['GCC']]
     */
    public function __construct(
        public readonly string $id,
        public readonly string $email = '',
        public readonly string $fullName = '',
        public readonly array $roles = [],
        public readonly array $capabilities = [],
        public readonly ?string $tenantId = null,
        public readonly array $attributes = [],
    ) {
        if (trim($id) === '') {
            throw new InvalidArgumentException('The Dashboard user id is required.');
        }
        if ($tenantId !== null && !preg_match('/^[A-Za-z0-9._-]+$/', $tenantId)) {
            throw new InvalidArgumentException('The tenant id may contain only letters, digits, ".", "_" and "-".');
        }
    }

    /**
     * @return array<string, mixed>
     */
    public function toTokenUser(): array
    {
        $user = [
            'id' => $this->id,
            'email' => $this->email,
            'fullName' => $this->fullName,
            'roles' => array_values(array_map('strval', $this->roles)),
            'capabilities' => array_values(array_map('strval', $this->capabilities)),
        ];
        if ($this->attributes !== []) {
            $user['attributes'] = array_map(
                static fn (mixed $values): array => array_values(array_map('strval', (array) $values)),
                $this->attributes,
            );
        }

        return $user;
    }

    public function fingerprint(): string
    {
        return hash('sha256', json_encode([$this->roles, $this->capabilities, $this->attributes], JSON_THROW_ON_ERROR));
    }
}
