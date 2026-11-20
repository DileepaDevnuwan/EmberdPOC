package om.osos.dashboard.sample;

import com.fasterxml.jackson.databind.JsonNode;
import om.osos.dashboard.host.OsosDashboardClient;
import om.osos.dashboard.host.PageQuery;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/my-api/dashboards")
public class MyDashboardController {

    private final OsosDashboardClient dashboards;

    public MyDashboardController(OsosDashboardClient dashboards) {
        this.dashboards = dashboards;
    }

    @GetMapping
    public JsonNode list(@RequestParam(defaultValue = "0") int skip, @RequestParam(defaultValue = "20") int top) {
        return dashboards.listDashboards(PageQuery.of(top, skip));
    }

    @GetMapping("/{id}")
    public JsonNode get(@PathVariable String id) {
        return dashboards.getDashboard(id);
    }

    @DeleteMapping("/{id}")
    public JsonNode delete(@PathVariable String id) {
        return dashboards.deleteDashboard(id);
    }
}
