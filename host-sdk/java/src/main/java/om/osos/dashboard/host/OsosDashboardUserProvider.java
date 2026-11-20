package om.osos.dashboard.host;

import jakarta.servlet.http.HttpServletRequest;

@FunctionalInterface
public interface OsosDashboardUserProvider {

    DashboardUser currentUser(HttpServletRequest request);
}
