package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardGrantEntry(
        String dashboardId,
        String grant) {

    public static DashboardGrantEntry view(String dashboardId) {
        return new DashboardGrantEntry(dashboardId, DashboardGrant.VIEW);
    }
}
