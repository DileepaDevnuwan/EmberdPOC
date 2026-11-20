package om.osos.dashboard.sample;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import om.osos.dashboard.host.DashboardUser;
import om.osos.dashboard.host.OsosDashboardUserProvider;
import org.springframework.stereotype.Component;

@Component
public class DemoUserProvider implements OsosDashboardUserProvider {

    @Override
    public DashboardUser currentUser(HttpServletRequest request) {
        String userId = request.getHeader("X-Demo-User");
        if (userId == null || userId.isBlank()) {
            return null;
        }
        return new DashboardUser(
                userId,
                userId + "@demo.local",
                "Demo " + userId,
                List.of("DEMO_ROLE"),
                List.of("TenantAdmin"),
                request.getHeader("X-Demo-Tenant"));
    }
}
