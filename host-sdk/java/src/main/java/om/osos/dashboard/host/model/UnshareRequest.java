package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UnshareRequest(
        PrincipalType principalType,
        String principalId) {

    public static UnshareRequest role(String role) {
        return new UnshareRequest(PrincipalType.Role, role);
    }

    public static UnshareRequest user(String userId) {
        return new UnshareRequest(PrincipalType.User, userId);
    }
}
