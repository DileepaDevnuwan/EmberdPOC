package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import om.osos.dashboard.host.DashboardGateway.DashboardCall;
import om.osos.dashboard.host.model.PrincipalType;
import om.osos.dashboard.host.model.SeedImportResult;
import om.osos.dashboard.host.model.SeedTenant;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class OsosDashboardClient extends DashboardEndpoints {

    private static final String SEED_IMPORT_PATH = "/api/v1/seed-packages/import";

    private final DashboardGateway gateway;
    private final ObjectMapper mapper;
    private final Supplier<DashboardUser> user;
    private final String module;

    public OsosDashboardClient(DashboardGateway gateway, OsosDashboardUserProvider users, ObjectMapper mapper) {
        this(gateway, mapper, () -> users.currentUser(currentRequest()), null);
    }

    private OsosDashboardClient(DashboardGateway gateway, ObjectMapper mapper, Supplier<DashboardUser> user, String module) {
        this.gateway = gateway;
        this.mapper = mapper;
        this.user = user;
        this.module = module;
    }

    public OsosDashboardClient forUser(DashboardUser fixedUser) {
        return new OsosDashboardClient(gateway, mapper, () -> fixedUser, module);
    }

    public OsosDashboardClient withModule(String moduleCode) {
        return new OsosDashboardClient(gateway, mapper, user, moduleCode);
    }

    public DashboardToken requestToken() {
        return gateway.tokens().issue(requireUser());
    }

    public DashboardResponse exchange(String method, String pathAndQuery, Object body, String moduleCode) {
        DashboardUser current = requireUser();
        try {
            return gateway.exchangeBuffered(current, DashboardCall.json(method, pathAndQuery, serialize(body), moduleCode));
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard call failed: " + e.getMessage());
        }
    }

    public JsonNode send(String method, String pathAndQuery, Object body, String moduleCode) {
        DashboardResponse response = checked(method, pathAndQuery, exchange(method, pathAndQuery, body, moduleCode));
        if (response.body() == null || response.body().length == 0) {
            return NullNode.getInstance();
        }
        try {
            return mapper.readTree(response.body());
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard response is not JSON", response.body(), response.contentType());
        }
    }

    public SeedImportResult importSeedPackage(SeedPackage seedPackage, List<SeedTenant> tenants) {
        String boundary = "osos" + UUID.randomUUID().toString().replace("-", "");
        byte[] options;
        try {
            options = mapper.writeValueAsBytes(Map.of(
                    "clientId", gateway.clientId(),
                    "clientSecret", gateway.clientSecret(),
                    "tenants", tenants));
        } catch (IOException e) {
            throw new IllegalArgumentException("Seed import options cannot be written as JSON", e);
        }
        String fileName = seedPackage.fileName().replaceAll("[\"\r\n]", "");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\""
                + fileName + "\"\r\nContent-Type: application/json\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(seedPackage.contents());
        body.writeBytes(("\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"options\"\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        body.writeBytes(options);
        body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        DashboardResponse response;
        try {
            response = gateway.postAnonymous(SEED_IMPORT_PATH, body.toByteArray(), "multipart/form-data; boundary=" + boundary);
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard call failed: " + e.getMessage());
        }
        if (!response.isSuccess()) {
            throw new OsosDashboardException(response.status(), seedImportMessage(response), response.body(),
                    response.contentType());
        }
        try {
            return mapper.readValue(response.body(), SeedImportResult.class);
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard response is not JSON", response.body(), response.contentType());
        }
    }

    public SeedImportResult importSeedPackage(Path packageFile, List<SeedTenant> tenants) {
        return importSeedPackage(SeedPackage.fromFile(packageFile, mapper), tenants);
    }

    private String seedImportMessage(DashboardResponse response) {
        String message = "The seed package import failed with status " + response.status();
        try {
            JsonNode errors = mapper.readTree(response.body()).path("errors");
            List<String> texts = new ArrayList<>();
            errors.forEach(error -> texts.add(error.asText()));
            return texts.isEmpty() ? message : message + ": " + String.join(" ", texts);
        } catch (IOException | RuntimeException e) {
            return message;
        }
    }

    public JsonNode get(String pathAndQuery) {
        return send("GET", pathAndQuery, null, defaultModule());
    }

    public JsonNode getModules() {
        return listModules();
    }

    public JsonNode listDashboards(PageQuery page) {
        return listAllDashboards(page);
    }

    public JsonNode listHubDashboards(String moduleCode, PageQuery page) {
        if (moduleCode == null || moduleCode.isBlank()) {
            throw new IllegalArgumentException("moduleCode is required for the Insight Hub");
        }
        return getInsightHub(moduleCode, page, moduleCode);
    }

    public JsonNode getDashboard(String id) {
        return getDashboard(id, false);
    }

    public JsonNode getPrincipalAccess(PrincipalType principalType, String principalId) {
        return getPrincipalAccess(principalType.name(), principalId);
    }

    public JsonNode savePrincipalAccess(PrincipalType principalType, String principalId, Object body) {
        return savePrincipalAccess(principalType.name(), principalId, body);
    }

    @Override
    protected JsonNode call(String method, String path, QueryString query, Object body, String moduleCode) {
        return send(method, query.appendTo(path), body, moduleCode);
    }

    @Override
    protected DashboardFile download(String path, String moduleCode) {
        DashboardUser current = requireUser();
        DashboardResponse response;
        try {
            response = gateway.exchangeBuffered(current, new DashboardCall("GET", path, null, null, "*/*", moduleCode));
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard call failed: " + e.getMessage());
        }
        return DashboardFile.from(checked("GET", path, response));
    }

    @Override
    protected String defaultModule() {
        return module;
    }

    @Override
    protected Object wrap(String key, Object body) {
        if (body == null || body instanceof String || body instanceof byte[]) {
            return body;
        }
        if (body instanceof Map<?, ?> map && map.size() == 1 && map.containsKey(key)) {
            return body;
        }
        if (body instanceof JsonNode node && node.isObject() && node.size() == 1 && node.has(key)) {
            return body;
        }
        return Map.of(key, body);
    }

    private DashboardResponse checked(String method, String path, DashboardResponse response) {
        if (!response.isSuccess()) {
            throw new OsosDashboardException(response.status(),
                    "Dashboard call " + method + " " + path + " returned " + response.status(),
                    response.body(), response.contentType());
        }
        return response;
    }

    private DashboardUser requireUser() {
        DashboardUser current = user.get();
        if (current == null) {
            throw new OsosDashboardException(401, "No signed-in user for the Dashboard call");
        }
        return current;
    }

    private byte[] serialize(Object body) {
        if (body == null) {
            return null;
        }
        if (body instanceof byte[] bytes) {
            return bytes;
        }
        if (body instanceof String text) {
            return text.getBytes(StandardCharsets.UTF_8);
        }
        try {
            return mapper.writeValueAsBytes(body);
        } catch (IOException e) {
            throw new IllegalArgumentException("Dashboard request body cannot be written as JSON", e);
        }
    }

    private static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest();
        }
        throw new IllegalStateException("No current HTTP request; use OsosDashboardClient.forUser(user) outside a request");
    }
}
