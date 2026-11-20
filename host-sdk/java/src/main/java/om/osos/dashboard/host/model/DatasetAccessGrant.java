package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DatasetAccessGrant(
        PrincipalType principalType,
        String principalId,
        DatasetAccessLevel level,
        String rowRuleColumn,
        String rowRuleAttribute,
        List<String> hiddenColumns) {

    public static DatasetAccessGrant role(String role, DatasetAccessLevel level) {
        return new DatasetAccessGrant(PrincipalType.Role, role, level, null, null, List.of());
    }

    public static DatasetAccessGrant user(String userId, DatasetAccessLevel level) {
        return new DatasetAccessGrant(PrincipalType.User, userId, level, null, null, List.of());
    }

    public DatasetAccessGrant withRowRule(String rowRuleColumn, String rowRuleAttribute) {
        return new DatasetAccessGrant(principalType, principalId, level, rowRuleColumn, rowRuleAttribute,
                hiddenColumns);
    }

    public DatasetAccessGrant withHiddenColumns(List<String> hiddenColumns) {
        return new DatasetAccessGrant(principalType, principalId, level, rowRuleColumn, rowRuleAttribute,
                hiddenColumns);
    }
}
