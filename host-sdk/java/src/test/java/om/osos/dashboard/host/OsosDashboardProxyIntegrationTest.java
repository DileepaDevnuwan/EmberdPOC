package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import om.osos.dashboard.host.MockDashboardServer.Recorded;
import om.osos.dashboard.host.MockDashboardServer.Reply;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

@SpringBootTest(classes = OsosDashboardProxyIntegrationTest.HostApp.class)
@AutoConfigureMockMvc
class OsosDashboardProxyIntegrationTest {

    private static final MockDashboardServer SERVER = startServer();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private OsosDashboardClient client;

    @Autowired
    private DashboardGateway gateway;

    @DynamicPropertySource
    static void dashboardProperties(DynamicPropertyRegistry registry) {
        registry.add("osos.dashboard.base-url", SERVER::baseUrl);
        registry.add("osos.dashboard.client-id", () -> "client-a");
        registry.add("osos.dashboard.client-secret", () -> "secret-a");
        registry.add("osos.dashboard.route-prefix", () -> "/osos-dashboard/api/v1/embed/");
        registry.add("osos.dashboard.parameters.company", () -> "7");
    }

    @AfterAll
    static void stopServer() {
        SERVER.close();
    }

    @BeforeEach
    void reset() {
        SERVER.reset();
        gateway.tokens().invalidateAll();
    }

    @Test
    void forwardsRequestAndStreamsBinaryResponseUnchanged() throws Exception {
        byte[] file = new byte[256];
        for (int i = 0; i < file.length; i++) {
            file[i] = (byte) i;
        }
        SERVER.api = request -> new Reply(200, "application/pdf", "attachment; filename=\"report.pdf\"", file);

        mvc.perform(post("/osos-dashboard/api/v1/embed/dashboard/42/exports?$top=5&$filter=contains(name,'a')")
                        .header("Authorization", "Bearer browser-token")
                        .header("Cookie", "SESSION=abc")
                        .header("X-Dashboard-Module", "SALES")
                        .header("X-Dashboard-Parameters", "{\"company\":\"999\"}")
                        .header("X-Test-User", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"pdf\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"report.pdf\""))
                .andExpect(content().bytes(file));

        assertThat(SERVER.apiRequests).hasSize(1);
        Recorded forwarded = SERVER.apiRequests.get(0);
        assertThat(forwarded.method()).isEqualTo("POST");
        assertThat(forwarded.pathAndQuery())
                .isEqualTo("/api/v1/embed/dashboard/42/exports?$top=5&$filter=contains(name,'a')");
        assertThat(forwarded.header("Authorization")).isEqualTo("Bearer tok-1");
        assertThat(forwarded.header("Cookie")).isNull();
        assertThat(forwarded.header("X-Dashboard-Module")).isEqualTo("SALES");
        assertThat(forwarded.header("X-Dashboard-Parameters")).isEqualTo("{\"company\":\"7\"}");
        assertThat(forwarded.header("Content-Type")).startsWith("application/json");
        assertThat(forwarded.bodyText()).isEqualTo("{\"format\":\"pdf\"}");
    }

    @Test
    void returnsUnauthorizedWithoutCallingDashboardWhenNoUser() throws Exception {
        mvc.perform(get("/osos-dashboard/api/v1/embed/config"))
                .andExpect(status().isUnauthorized());

        assertThat(SERVER.tokenRequests).isEmpty();
        assertThat(SERVER.apiRequests).isEmpty();
    }

    @Test
    void passesDashboardErrorsThroughWithStatusAndBody() throws Exception {
        SERVER.api = request -> Reply.json(404, "{\"message\":\"Dashboard not found\"}");

        mvc.perform(get("/osos-dashboard/api/v1/embed/dashboard/missing").header("X-Test-User", "alice"))
                .andExpect(status().isNotFound())
                .andExpect(content().json("{\"message\":\"Dashboard not found\"}"));
    }

    @Test
    void reusesTokenAcrossProxyCallsOfTheSameUser() throws Exception {
        mvc.perform(get("/osos-dashboard/api/v1/embed/config").header("X-Test-User", "alice"))
                .andExpect(status().isOk());
        mvc.perform(get("/osos-dashboard/api/v1/embed/modules").header("X-Test-User", "alice"))
                .andExpect(status().isOk());

        assertThat(SERVER.tokenRequests).hasSize(1);
    }

    @Test
    void typedClientEndpointUsesCurrentUserAndBuildsPaths() throws Exception {
        SERVER.api = request -> Reply.json(200, "{\"id\":\"d-1\",\"name\":\"Sales\"}");

        mvc.perform(get("/my-api/dashboards/d-1").header("X-Test-User", "bob"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"id\":\"d-1\",\"name\":\"Sales\"}"));

        assertThat(SERVER.apiRequests.get(0).pathAndQuery()).isEqualTo("/api/v1/embed/dashboard/d-1?editMode=false");
        assertThat(SERVER.tokenRequests.get(0).bodyText()).contains("\"id\":\"bob\"");
    }

    @Test
    void typedClientErrorsKeepDashboardStatus() throws Exception {
        SERVER.api = request -> Reply.json(403, "{\"message\":\"forbidden\"}");

        mvc.perform(get("/my-api/dashboards/d-2").header("X-Test-User", "bob"))
                .andExpect(status().isForbidden())
                .andExpect(content().json("{\"message\":\"forbidden\"}"));
    }

    @Test
    void typedClientListCallsUseODataPaging() {
        SERVER.api = request -> Reply.json(200, "{\"items\":[],\"count\":0}");
        OsosDashboardClient asCarol = client.forUser(new DashboardUser("carol", null, null, List.of(), List.of(), "t-9"));

        JsonNode page = asCarol.listFilters("SALES", PageQuery.of(10, 20).withFilter("contains(tolower(name),'x y')"));
        asCarol.listHubDashboards("HR", PageQuery.of(200, 0));
        asCarol.deleteDataset("ds 1");

        assertThat(page.path("count").asInt()).isZero();
        assertThat(SERVER.apiRequests.get(0).pathAndQuery()).isEqualTo(
                "/api/v1/embed/dashboard-filters?$top=10&$skip=20&$count=true"
                        + "&$filter=contains%28tolower%28name%29%2C%27x%20y%27%29&moduleScope=SALES");
        assertThat(SERVER.apiRequests.get(1).pathAndQuery())
                .isEqualTo("/api/v1/embed/dashboard/hub?$top=200&$skip=0&$count=true&moduleCode=HR");
        assertThat(SERVER.apiRequests.get(1).header("X-Dashboard-Module")).isEqualTo("HR");
        assertThat(SERVER.apiRequests.get(2).method()).isEqualTo("DELETE");
        assertThat(SERVER.apiRequests.get(2).pathAndQuery()).isEqualTo("/api/v1/embed/dashboard-datasets/ds%201");
        assertThat(SERVER.tokenRequests.get(0).bodyText()).contains("\"tenantId\":\"t-9\"");
    }

    @Test
    void typedClientOutsideRequestNeedsExplicitUser() {
        RequestAttributes bound = RequestContextHolder.getRequestAttributes();
        RequestContextHolder.resetRequestAttributes();
        try {
            assertThatThrownBy(() -> client.getConfig()).isInstanceOf(IllegalStateException.class);
        } finally {
            RequestContextHolder.setRequestAttributes(bound);
        }
    }

    private static MockDashboardServer startServer() {
        try {
            return new MockDashboardServer();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class HostApp {

        @Bean
        OsosDashboardUserProvider userProvider() {
            return request -> {
                String id = request.getHeader("X-Test-User");
                return id == null ? null : new DashboardUser(id, id + "@x.com", id, List.of("SALES"),
                        List.of("TenantAdmin"), "tenant-1");
            };
        }

        @Bean
        MyDashboardController myDashboardController(OsosDashboardClient client) {
            return new MyDashboardController(client);
        }
    }

    @RestController
    static class MyDashboardController {

        private final OsosDashboardClient client;

        MyDashboardController(OsosDashboardClient client) {
            this.client = client;
        }

        @GetMapping("/my-api/dashboards/{id}")
        JsonNode dashboard(@PathVariable("id") String id) {
            return client.getDashboard(id);
        }
    }
}
