package om.osos.dashboard.host.model;

import java.util.List;

public record SeedTenant(String tenantId, List<SeedConnection> defaultConnections) {
}
