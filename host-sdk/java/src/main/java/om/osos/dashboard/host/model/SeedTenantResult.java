package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SeedTenantResult(String tenantId, String status, String dashboardId, Map<String, String> dataSources,
                               String message) {

    public boolean created() {
        return "Created".equals(status);
    }
}
