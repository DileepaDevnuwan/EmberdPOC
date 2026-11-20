package om.osos.dashboard.host;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

final class MockDashboardServer implements AutoCloseable {

    record Recorded(String method, String pathAndQuery, Map<String, List<String>> headers, byte[] body) {

        String header(String name) {
            return headers.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                    .map(entry -> entry.getValue().get(0))
                    .findFirst()
                    .orElse(null);
        }

        String bodyText() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    record Reply(int status, String contentType, String contentDisposition, byte[] body) {

        static Reply json(int status, String json) {
            return new Reply(status, "application/json; charset=utf-8", null, json.getBytes(StandardCharsets.UTF_8));
        }
    }

    private final HttpServer server;
    final List<Recorded> tokenRequests = new CopyOnWriteArrayList<>();
    final List<Recorded> apiRequests = new CopyOnWriteArrayList<>();
    final AtomicInteger tokenCounter = new AtomicInteger();
    volatile Function<Integer, Instant> tokenExpiry = n -> Instant.now().plusSeconds(900);
    volatile int tokenStatus = 200;
    volatile Function<Recorded, Reply> api = request -> Reply.json(200, "{}");

    MockDashboardServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void reset() {
        tokenRequests.clear();
        apiRequests.clear();
        tokenCounter.set(0);
        tokenStatus = 200;
        tokenExpiry = n -> Instant.now().plusSeconds(900);
        api = request -> Reply.json(200, "{}");
    }

    private void handle(HttpExchange exchange) throws IOException {
        String uri = exchange.getRequestURI().getRawPath()
                + (exchange.getRequestURI().getRawQuery() == null ? "" : "?" + exchange.getRequestURI().getRawQuery());
        Recorded recorded = new Recorded(exchange.getRequestMethod(), uri, Map.copyOf(exchange.getRequestHeaders()),
                exchange.getRequestBody().readAllBytes());
        Reply reply;
        if (uri.equals("/api/v1/embed/token")) {
            tokenRequests.add(recorded);
            if (tokenStatus != 200) {
                reply = Reply.json(tokenStatus, "{\"message\":\"rejected\"}");
            } else {
                int n = tokenCounter.incrementAndGet();
                reply = Reply.json(200, "{\"token\":\"tok-" + n + "\",\"expiresAt\":\"" + tokenExpiry.apply(n) + "\",\"warning\":null}");
            }
        } else {
            apiRequests.add(recorded);
            reply = api.apply(recorded);
        }
        if (reply.contentType() != null) {
            exchange.getResponseHeaders().add("Content-Type", reply.contentType());
        }
        if (reply.contentDisposition() != null) {
            exchange.getResponseHeaders().add("Content-Disposition", reply.contentDisposition());
        }
        exchange.sendResponseHeaders(reply.status(), reply.body().length == 0 ? -1 : reply.body().length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(reply.body());
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
