package om.osos.dashboard.host;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The signed-in product user, as the Dashboard token carries it.
 *
 * @param attributes row-rule values per attribute name, for example {@code Map.of("branchIds", List.of("3", "7"))};
 *                   a dataset grant with a row rule shows only the rows whose column matches one of these values
 */
public record DashboardUser(
        String id,
        String email,
        String fullName,
        List<String> roles,
        List<String> capabilities,
        String tenantId,
        Map<String, List<String>> attributes) {

    private static final Pattern TENANT_ID = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    public DashboardUser {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("DashboardUser.id is required");
        }
        if (tenantId != null && tenantId.isBlank()) {
            tenantId = null;
        }
        if (tenantId != null && !TENANT_ID.matcher(tenantId).matches()) {
            throw new IllegalArgumentException("DashboardUser.tenantId may contain only letters, digits, '.', '_' and '-'");
        }
        roles = roles == null ? List.of() : List.copyOf(roles);
        capabilities = capabilities == null ? List.of() : List.copyOf(capabilities);
        Map<String, List<String>> copy = new LinkedHashMap<>();
        if (attributes != null) {
            attributes.forEach((name, values) -> {
                if (name != null && !name.isBlank()) {
                    copy.put(name, values == null ? List.of() : List.copyOf(values));
                }
            });
        }
        attributes = Map.copyOf(copy);
    }

    public DashboardUser(String id, String email, String fullName, List<String> roles, List<String> capabilities,
                         String tenantId) {
        this(id, email, fullName, roles, capabilities, tenantId, Map.of());
    }

    public DashboardUser(String id, String email, String fullName, List<String> roles, List<String> capabilities) {
        this(id, email, fullName, roles, capabilities, null, Map.of());
    }
}
