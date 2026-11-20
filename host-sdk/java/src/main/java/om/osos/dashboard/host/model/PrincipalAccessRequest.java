package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PrincipalAccessRequest(
        List<DashboardGrantEntry> dashboards,
        List<DatasetGrantEntry> datasets) {

    public PrincipalAccessRequest {
        dashboards = dashboards == null ? List.of() : List.copyOf(dashboards);
        datasets = datasets == null ? List.of() : List.copyOf(datasets);
    }

    public static PrincipalAccessRequest of(List<DashboardGrantEntry> dashboards, List<DatasetGrantEntry> datasets) {
        return new PrincipalAccessRequest(dashboards, datasets);
    }
}
