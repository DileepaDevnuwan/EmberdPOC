package om.osos.poc;

import java.util.List;
import java.util.Map;
import om.osos.dashboard.host.DashboardUser;

/**
 * The four demo users of this host. A real product reads its own users table; the ids, roles and attributes here
 * are what the Dashboard token carries, so role grants on the Access page must use these role names.
 */
public final class DemoUsers {

    public static final String TENANT = "poc-java";
    public static final String DEFAULT_ID = "java-admin";

    public static final List<DashboardUser> ALL = List.of(
            user("java-admin", "Admin", List.of("Admin"), List.of("TenantAdmin"), Map.of()),
            user("java-designer", "Designer", List.of("Designer"), List.of("Viewer", "Builder", "DatasetAdmin"), Map.of()),
            user("java-sales", "Sales viewer", List.of("Sales"), List.of("Viewer"), Map.of("region", List.of("North"))),
            user("java-hr", "HR viewer", List.of("HR"), List.of("Viewer"), Map.of()));

    public static final List<String> ROLES = List.of("Admin", "Designer", "Sales", "HR");

    private DemoUsers() {
    }

    public static DashboardUser find(String id) {
        return ALL.stream().filter(user -> user.id().equals(id)).findFirst().orElse(null);
    }

    private static DashboardUser user(String id, String name, List<String> roles, List<String> capabilities,
                                      Map<String, List<String>> attributes) {
        return new DashboardUser(id, id + "@poc.local", name, roles, capabilities, TENANT, attributes);
    }
}
