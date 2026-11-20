package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.List;
import om.osos.dashboard.host.DashboardGateway.DashboardCall;
import om.osos.dashboard.host.MockDashboardServer.Reply;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardGatewayTest {

    private static final DashboardUser USER = new DashboardUser("u1", null, null, List.of(), List.of(), null);

    private MockDashboardServer server;
    private DashboardGateway gateway;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockDashboardServer();
        OsosDashboardProperties properties = new OsosDashboardProperties();
        properties.setBaseUrl(server.baseUrl());
        properties.setClientId("c");
        properties.setClientSecret("s");
        gateway = new DashboardGateway(properties, new ObjectMapper(), HttpClient.newHttpClient());
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void retriesOnceWithFreshTokenAfter401() throws Exception {
        server.api = request -> "Bearer tok-1".equals(request.header("Authorization"))
                ? Reply.json(401, "{}")
                : Reply.json(200, "{\"ok\":true}");

        DashboardResponse response = gateway.exchangeBuffered(USER,
                DashboardCall.json("POST", "dashboard", "{\"a\":1}".getBytes(), "SALES"));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.bodyAsString()).isEqualTo("{\"ok\":true}");
        assertThat(server.tokenRequests).hasSize(2);
        assertThat(server.apiRequests).hasSize(2);
        assertThat(server.apiRequests.get(1).bodyText()).isEqualTo("{\"a\":1}");
        assertThat(server.apiRequests.get(1).header("Authorization")).isEqualTo("Bearer tok-2");
    }

    @Test
    void secondUnauthorizedIsReturnedWithoutLooping() throws Exception {
        server.api = request -> Reply.json(401, "{\"message\":\"no\"}");

        DashboardResponse response = gateway.exchangeBuffered(USER, DashboardCall.json("GET", "config", null, null));

        assertThat(response.status()).isEqualTo(401);
        assertThat(server.apiRequests).hasSize(2);
    }

    @Test
    void escapesCharactersThatAreNotValidInUris() {
        assertThat(DashboardGateway.escapeUnsafe("http://h/a?$filter=x eq \"é\"&b=%20"))
                .isEqualTo("http://h/a?$filter=x%20eq%20%22%C3%A9%22&b=%20");
    }
}
