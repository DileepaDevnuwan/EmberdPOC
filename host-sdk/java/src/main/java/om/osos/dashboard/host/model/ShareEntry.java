package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShareEntry(
        PrincipalType principalType,
        String principalId,
        String grant) {

    public static ShareEntry role(String role, String grant) {
        return new ShareEntry(PrincipalType.Role, role, grant);
    }

    public static ShareEntry user(String userId, String grant) {
        return new ShareEntry(PrincipalType.User, userId, grant);
    }
}
