package om.osos.poc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import om.osos.dashboard.host.OsosDashboardClient;
import om.osos.dashboard.host.PageQuery;
import om.osos.dashboard.host.model.DashboardRequest;
import om.osos.dashboard.host.model.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Way 2 (A + B): only the calls that need the host's own logic get a host endpoint (Insight Hub list, new dashboard).
 * Each one runs the host logic, then calls the OSOS Dashboard service through OsosDashboardClient.
 * Every other call of the OSOS elements goes through the library proxy (B) with no code here.
 */
@RestController
@RequestMapping("/my-api")
public class InsightHubController {

    private static final Logger AUDIT = LoggerFactory.getLogger("host-audit");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OsosDashboardClient client;
    private final PocUserProvider users;

    public InsightHubController(OsosDashboardClient client, PocUserProvider users) {
        this.client = client;
        this.users = users;
    }

    /** Insight Hub list of one module. Host logic: every name gets a "· Java" mark, so you can see the host changed the data. */
    @GetMapping("/hub")
    public JsonNode hub(@RequestParam(defaultValue = "SALES") String module,
                        @RequestParam(defaultValue = "") String search) {
        PageQuery page = PageQuery.of(50, 0).withOrderBy("CreatedDate desc");
        if (!search.isBlank()) {
            page = page.withFilter("contains(tolower(name),'" + search.toLowerCase().replace("'", "''") + "')");
        }
        JsonNode hub = client.listHubDashboards(module, page);
        for (JsonNode item : hub.path("items")) {
            ((ObjectNode) item).put("name", item.path("name").asText() + " · Java");
        }
        return hub;
    }

    /**
     * New dashboard. Host logic: its own unique code and name suffix, and an audit line. The page then opens
     * the OSOS builder (through the proxy) to add widgets and publish.
     */
    @PostMapping("/dashboards")
    public Map<String, String> create(@RequestBody NewDashboard body, HttpServletRequest request) {
        String code = "JAVA_" + LocalDateTime.now().format(STAMP);
        String name = body.name() + " " + code.substring(code.length() - 6);

        String id = client.withModule(body.moduleCode()).createDashboard(new DashboardRequest(
                null, code, name, body.description(), body.moduleCode(), false, false, body.tags(), Status.Active)).asText();
        AUDIT.info("Dashboard {} created by {}", code, users.currentUser(request).id());

        return Map.of("id", id, "code", code, "name", name);
    }

    public record NewDashboard(String name, String description, String moduleCode, String tags) {
    }
}
