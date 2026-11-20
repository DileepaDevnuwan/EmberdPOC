package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardRequest(
        String id,
        String code,
        String name,
        String description,
        String moduleCode,
        boolean isShared,
        boolean isDefault,
        String tags,
        Status status) {

    public static DashboardRequest of(String code, String name, String moduleCode) {
        return new DashboardRequest(null, code, name, null, moduleCode, false, false, null, Status.Active);
    }

    public DashboardRequest withId(String id) {
        return new DashboardRequest(id, code, name, description, moduleCode, isShared, isDefault, tags, status);
    }

    public DashboardRequest withName(String name) {
        return new DashboardRequest(id, code, name, description, moduleCode, isShared, isDefault, tags, status);
    }

    public DashboardRequest withDescription(String description) {
        return new DashboardRequest(id, code, name, description, moduleCode, isShared, isDefault, tags, status);
    }

    public DashboardRequest withTags(String tags) {
        return new DashboardRequest(id, code, name, description, moduleCode, isShared, isDefault, tags, status);
    }

    public DashboardRequest withStatus(Status status) {
        return new DashboardRequest(id, code, name, description, moduleCode, isShared, isDefault, tags, status);
    }
}
