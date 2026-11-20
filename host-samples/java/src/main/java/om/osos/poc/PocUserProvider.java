package om.osos.poc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import om.osos.dashboard.host.DashboardUser;
import om.osos.dashboard.host.OsosDashboardUserProvider;
import org.springframework.stereotype.Component;

/**
 * The signed-in user of this host. A real product reads its own login (Spring Security, its session) here;
 * the POC keeps the demo user picked in the header in the HTTP session. The tenant is always "poc-java".
 */
@Component
public class PocUserProvider implements OsosDashboardUserProvider {

    static final String SESSION_KEY = "poc.userId";

    @Override
    public DashboardUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(SESSION_KEY);
        DashboardUser user = id == null ? null : DemoUsers.find(id.toString());
        return user != null ? user : DemoUsers.find(DemoUsers.DEFAULT_ID);
    }
}
