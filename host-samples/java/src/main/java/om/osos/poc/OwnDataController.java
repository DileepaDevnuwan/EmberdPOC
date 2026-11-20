package om.osos.poc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Way 3: the host's own endpoints answer from the host's own data. There is no OSOS Dashboard service call.
 * The host keeps dashboards in its own format and its own sales rows, and formats each answer as the OSOS
 * elements expect (the same JSON shape the OSOS Dashboard service returns).
 */
@RestController
@RequestMapping("/my-api/own")
public class OwnDataController {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ObjectMapper json;
    private final JsonNode chartTemplates;
    private final JsonNode salesRows;
    private final Map<String, ObjectNode> dashboards = new ConcurrentHashMap<>();
    private final Map<String, ObjectNode> widgets = new ConcurrentHashMap<>();

    public OwnDataController(ObjectMapper json, @Value("${POC_OWN_DATA:../own-data}") String ownData) throws IOException {
        this.json = json;
        Path root = Path.of(ownData);
        this.chartTemplates = json.readTree(root.resolve("chart-templates.json").toFile());
        this.salesRows = json.readTree(root.resolve("sales.json").toFile());
        for (JsonNode dashboard : json.readTree(root.resolve("dashboards.json").toFile())) {
            store((ObjectNode) dashboard);
        }
    }

    /** Insight Hub list from the host's own dashboards: { count, items } as the OSOS hub returns it. */
    @GetMapping("/hub")
    public ObjectNode hub() {
        ArrayNode items = json.createArrayNode();
        dashboards.values().stream()
                .sorted((a, b) -> b.path("createdDate").asText().compareTo(a.path("createdDate").asText()))
                .forEach(dashboard -> items.addObject()
                        .put("id", dashboard.path("id").asText())
                        .put("code", dashboard.path("code").asText())
                        .put("name", dashboard.path("name").asText())
                        .put("description", dashboard.path("description").asText())
                        .put("moduleCode", dashboard.path("moduleCode").asText())
                        .put("publishState", 1)
                        .put("publishedVersion", 1)
                        .put("status", 0)
                        .put("widgetCount", dashboard.path("widgets").size())
                        .put("createdDate", dashboard.path("createdDate").asText()));
        ObjectNode page = json.createObjectNode();
        page.put("count", items.size());
        page.set("items", items);
        page.set("favoriteIds", json.createArrayNode());
        return page;
    }

    /** Create in the host's own store. Every new dashboard gets one bar chart over the host's sales. */
    @PostMapping("/dashboards")
    public Map<String, String> create(@RequestBody InsightHubController.NewDashboard body) {
        String code = "OWN_" + LocalDateTime.now().format(STAMP);
        ObjectNode dashboard = json.createObjectNode()
                .put("id", UUID.randomUUID().toString())
                .put("code", code)
                .put("name", body.name() + " " + code.substring(code.length() - 6) + " (host data)")
                .put("description", body.description())
                .put("moduleCode", body.moduleCode());
        dashboard.putArray("widgets").addObject()
                .put("id", UUID.randomUUID().toString())
                .put("title", "Sales by branch")
                .put("chartTemplateCode", "BAR_VERTICAL")
                .put("labelField", "branch")
                .put("valueField", "amount")
                .put("x", 0).put("y", 0).put("cols", 12).put("rows", 4);
        store(dashboard);
        return Map.of("id", dashboard.path("id").asText(), "code", code);
    }

    /** The dashboard in the shape of GET /dashboard/{id} (DashboardDetailDto). */
    @GetMapping("/dashboards/{id}")
    public ObjectNode dashboard(@PathVariable String id) {
        ObjectNode own = find(dashboards, id);
        ObjectNode detail = json.createObjectNode()
                .put("id", id)
                .put("code", own.path("code").asText())
                .put("name", own.path("name").asText())
                .put("description", own.path("description").asText())
                .put("moduleCode", own.path("moduleCode").asText())
                .put("isShared", false).put("isDefault", false).put("isChild", false)
                .put("publishState", 1).put("currentVersion", 1).put("publishedVersion", 1)
                .put("canEdit", false).put("canClone", false).put("status", 0);
        ArrayNode cells = json.createArrayNode();
        ArrayNode widgetList = detail.putArray("widgets");
        int order = 0;
        for (JsonNode widget : own.path("widgets")) {
            ObjectNode config = json.createObjectNode()
                    .put("labelField", widget.path("labelField").asText())
                    .put("valueField", widget.path("valueField").asText())
                    .put("groupByField", widget.path("labelField").asText())
                    .put("aggregation", "SUM");
            widgetList.addObject()
                    .put("id", widget.path("id").asText())
                    .put("title", widget.path("title").asText())
                    .put("chartTemplateCode", widget.path("chartTemplateCode").asText())
                    .put("widgetMode", 0)
                    .put("datasetDefinitionId", "0c000000-0000-4000-8000-000000000001")
                    .put("widgetConfigJson", config.toString())
                    .put("widgetFormatJson", "{}")
                    .put("displayOrder", order++)
                    .put("drillDownEnabled", false)
                    .put("allowCommonFilter", false)
                    .putArray("drillConfigs");
            cells.addObject()
                    .put("widgetId", widget.path("id").asText())
                    .put("x", widget.path("x").asInt()).put("y", widget.path("y").asInt())
                    .put("cols", widget.path("cols").asInt()).put("rows", widget.path("rows").asInt());
        }
        detail.putObject("layout")
                .put("dashboardId", id)
                .put("layoutData", cells.toString())
                .put("gridColumns", 12)
                .put("rowHeightPx", 100)
                .put("version", 1);
        detail.putArray("permissions");
        return detail;
    }

    @GetMapping("/dashboards/{id}/filters")
    public ArrayNode filters(@PathVariable String id) {
        return json.createArrayNode();
    }

    @GetMapping("/chart-templates")
    public JsonNode chartTemplates() {
        return chartTemplates;
    }

    @GetMapping("/exports")
    public ArrayNode exports() {
        return json.createArrayNode();
    }

    /** Widget data: the host's own business logic (sum of amount per label) in the UniversalDataset shape. */
    @PostMapping("/widgets/{id}/data")
    public ObjectNode widgetData(@PathVariable String id) {
        ObjectNode widget = find(widgets, id);
        String label = widget.path("labelField").asText();
        String value = widget.path("valueField").asText();
        Map<String, Double> totals = new LinkedHashMap<>();
        for (JsonNode row : salesRows) {
            totals.merge(row.path(label).asText(), row.path(value).asDouble(), Double::sum);
        }
        double total = totals.values().stream().mapToDouble(Double::doubleValue).sum();

        String template = widget.path("chartTemplateCode").asText();
        int dataShape = 0;
        for (JsonNode chart : chartTemplates) {
            if (chart.path("code").asText().equals(template)) {
                dataShape = chart.path("dataShape").asInt();
            }
        }

        ObjectNode data = json.createObjectNode();
        ArrayNode rawRows = data.putArray("rawRows");
        totals.forEach((name, amount) -> rawRows.addObject().put(label, name).put(value, amount));
        if (dataShape == 1) {
            ArrayNode slices = data.putObject("slicePayload").putArray("data");
            totals.forEach((name, amount) -> slices.addObject().put("name", name).put("value", amount));
        } else {
            ObjectNode xy = data.putObject("xyPayload");
            List.copyOf(totals.keySet()).forEach(xy.putArray("labels")::add);
            totals.values().forEach(xy.putArray("values")::add);
            xy.put("kpi", total);
        }
        data.putObject("metadata")
                .put("dataShape", dataShape)
                .put("totalRows", totals.size())
                .put("executionMs", 1)
                .put("drillLevel", 0)
                .put("pageNumber", 0).put("pageSize", 0).put("totalPages", 0)
                .put("valueIsPercent", false)
                .put("drillMode", 0)
                .putArray("drillContext");
        data.putNull("metricMeta");
        return data;
    }

    private void store(ObjectNode dashboard) {
        dashboard.put("createdDate", LocalDateTime.now().toString());
        dashboards.put(dashboard.path("id").asText(), dashboard);
        for (JsonNode widget : dashboard.path("widgets")) {
            widgets.put(widget.path("id").asText(), (ObjectNode) widget);
        }
    }

    private static ObjectNode find(Map<String, ObjectNode> store, String id) {
        ObjectNode found = store.get(id);
        if (found == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found in the host's own data: " + id);
        }
        return found;
    }
}
