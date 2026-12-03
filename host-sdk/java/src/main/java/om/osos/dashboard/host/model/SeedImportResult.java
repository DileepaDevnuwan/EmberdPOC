package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SeedImportResult(List<SeedTenantResult> results) {

    public boolean allCreated() {
        return results != null && !results.isEmpty() && results.stream().allMatch(SeedTenantResult::created);
    }

    public Optional<SeedTenantResult> forTenant(String tenantId) {
        return results == null ? Optional.empty()
                : results.stream().filter(result -> tenantId.equals(result.tenantId())).findFirst();
    }
}
