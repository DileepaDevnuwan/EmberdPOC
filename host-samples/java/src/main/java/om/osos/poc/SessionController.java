package om.osos.poc;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import om.osos.dashboard.host.DashboardUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The host's own session: who is signed in, the demo user switch, and the host's roles and users. */
@RestController
@RequestMapping("/my-api")
public class SessionController {

    private final PocUserProvider users;
    private final String dashboardUrl;

    public SessionController(PocUserProvider users, @Value("${osos.dashboard.base-url}") String dashboardUrl) {
        this.users = users;
        this.dashboardUrl = dashboardUrl;
    }

    @GetMapping("/host")
    public Map<String, Object> host(HttpServletRequest request) {
        Map<String, Object> host = new LinkedHashMap<>();
        host.put("name", "Java host (Spring Boot)");
        host.put("tenant", DemoUsers.TENANT);
        host.put("dashboardUrl", dashboardUrl);
        host.put("user", describe(users.currentUser(request)));
        host.put("users", DemoUsers.ALL.stream().map(SessionController::describe).toList());
        return host;
    }

    /** Signs in as another demo user. The next Dashboard call gets a token with that user's roles. */
    @PostMapping("/session/user")
    public Map<String, Object> switchUser(@RequestBody SwitchUser body, HttpServletRequest request) {
        DashboardUser user = DemoUsers.find(body.userId());
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown demo user.");
        }
        request.getSession(true).setAttribute(PocUserProvider.SESSION_KEY, user.id());
        return describe(user);
    }

    /** Roles and users offered on the Access page and in the data connection permissions. Ids match the token. */
    @GetMapping("/roles-and-users")
    public Map<String, List<Map<String, String>>> rolesAndUsers() {
        return Map.of(
                "roles", DemoUsers.ROLES.stream().map(role -> Map.of("id", role, "name", role)).toList(),
                "users", DemoUsers.ALL.stream().map(user -> Map.of("id", user.id(), "name", user.fullName(), "email", user.email())).toList());
    }

    private static Map<String, Object> describe(DashboardUser user) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.id());
        view.put("name", user.fullName());
        view.put("roles", user.roles());
        view.put("capabilities", user.capabilities());
        view.put("attributes", user.attributes());
        return view;
    }

    public record SwitchUser(String userId) {
    }
}
