package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardTokenServiceTest {

    private static final DashboardUser ALICE = new DashboardUser("alice", "a@x.com", "Alice", List.of("SALES"),
            List.of("TenantAdmin"), "tenant-1");

    private final ObjectMapper mapper = new ObjectMapper();
    private MockDashboardServer server;
    private OsosDashboardProperties properties;
    private MutableClock clock;
    private DashboardTokenService tokens;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockDashboardServer();
        properties = new OsosDashboardProperties();
        properties.setBaseUrl(server.baseUrl() + "/");
        properties.setClientId("client-a");
        properties.setClientSecret("secret-a");
        properties.setParameters(Map.of("company", "7"));
        clock = new MutableClock(Instant.parse("2026-01-01T10:00:00Z"));
        tokens = new DashboardTokenService(properties, HttpClient.newHttpClient(), mapper, clock);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void cachesTokenPerTenantAndUserUntilRefreshWindow() {
        server.tokenExpiry = n -> clock.instant().plusSeconds(600);

        String first = tokens.token(ALICE);
        String second = tokens.token(ALICE);
        assertThat(first).isEqualTo("tok-1").isEqualTo(second);
        assertThat(server.tokenRequests).hasSize(1);

        clock.now = clock.now.plusSeconds(530);
        assertThat(tokens.token(ALICE)).isEqualTo("tok-1");

        clock.now = clock.now.plusSeconds(20);
        assertThat(tokens.token(ALICE)).isEqualTo("tok-2");
        assertThat(server.tokenRequests).hasSize(2);
    }

    @Test
    void separatesTokensByTenant() {
        DashboardUser sameIdOtherTenant = new DashboardUser("alice", "a@x.com", "Alice", List.of(), List.of(), "tenant-2");

        assertThat(tokens.token(ALICE)).isEqualTo("tok-1");
        assertThat(tokens.token(sameIdOtherTenant)).isEqualTo("tok-2");
        assertThat(tokens.token(ALICE)).isEqualTo("tok-1");
        assertThat(server.tokenRequests).hasSize(2);
    }

    @Test
    void sendsClientUserTenantAndParameters() throws Exception {
        tokens.token(ALICE);

        JsonNode body = mapper.readTree(server.tokenRequests.get(0).body());
        assertThat(server.tokenRequests.get(0).method()).isEqualTo("POST");
        assertThat(body.path("clientId").asText()).isEqualTo("client-a");
        assertThat(body.path("clientSecret").asText()).isEqualTo("secret-a");
        assertThat(body.path("tenantId").asText()).isEqualTo("tenant-1");
        assertThat(body.path("user").path("id").asText()).isEqualTo("alice");
        assertThat(body.path("user").path("roles").get(0).asText()).isEqualTo("SALES");
        assertThat(body.path("user").path("capabilities").get(0).asText()).isEqualTo("TenantAdmin");
        assertThat(body.path("parameters").path("company").asText()).isEqualTo("7");
    }

    @Test
    void invalidateDropsOnlyTheMatchingToken() {
        tokens.token(ALICE);
        tokens.invalidate(ALICE, "other");
        assertThat(tokens.token(ALICE)).isEqualTo("tok-1");

        tokens.invalidate(ALICE, "tok-1");
        assertThat(tokens.token(ALICE)).isEqualTo("tok-2");
    }

    @Test
    void concurrentCallersShareOneTokenRequest() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            List<Future<String>> results = pool.invokeAll(java.util.Collections.nCopies(32, () -> tokens.token(ALICE)));
            for (Future<String> result : results) {
                assertThat(result.get(10, TimeUnit.SECONDS)).isEqualTo("tok-1");
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(server.tokenRequests).hasSize(1);
    }

    @Test
    void wrongClientBecomesBadGatewayAndSecretIsNotInMessage() {
        server.tokenStatus = 401;

        assertThatThrownBy(() -> tokens.token(ALICE))
                .isInstanceOf(OsosDashboardException.class)
                .satisfies(e -> {
                    OsosDashboardException error = (OsosDashboardException) e;
                    assertThat(error.getStatus()).isEqualTo(502);
                    assertThat(error.getMessage()).doesNotContain("secret-a");
                });
    }

    @Test
    void badRequestFromTokenEndpointIsPassedThrough() {
        server.tokenStatus = 400;

        assertThatThrownBy(() -> tokens.token(ALICE))
                .isInstanceOf(OsosDashboardException.class)
                .extracting(e -> ((OsosDashboardException) e).getStatus())
                .isEqualTo(400);
    }

    @Test
    void rejectsInvalidTenantId() {
        assertThatThrownBy(() -> new DashboardUser("u", null, null, null, null, "bad tenant!"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    static final class MutableClock extends Clock {

        volatile Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
