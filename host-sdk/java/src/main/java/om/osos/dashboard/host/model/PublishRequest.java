package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PublishRequest(
        String dashboardId,
        String changeNote) {

    public static PublishRequest of(String changeNote) {
        return new PublishRequest(null, changeNote);
    }
}
