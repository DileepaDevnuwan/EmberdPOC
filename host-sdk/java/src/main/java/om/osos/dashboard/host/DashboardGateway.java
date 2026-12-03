package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class DashboardGateway {

    public static final String MODULE_HEADER = "X-Dashboard-Module";
    public static final String PARAMETERS_HEADER = "X-Dashboard-Parameters";
    private static final String EMBED_PATH = "/api/v1/embed/";
    private static final String UNSAFE_URI_CHARS = "\"<>\\^`{|}";

    private final OsosDashboardProperties properties;
    private final DashboardTokenService tokens;
    private final HttpClient http;
    private final String baseUrl;
    private final String parametersHeader;

    public DashboardGateway(OsosDashboardProperties properties, ObjectMapper mapper) {
        this(properties, mapper, HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    }

    DashboardGateway(OsosDashboardProperties properties, ObjectMapper mapper, HttpClient http) {
        this(properties, new DashboardTokenService(properties, http, mapper), http, mapper);
    }

    DashboardGateway(OsosDashboardProperties properties, DashboardTokenService tokens, HttpClient http, ObjectMapper mapper) {
        this.properties = properties;
        this.tokens = tokens;
        this.http = http;
        this.baseUrl = properties.normalizedBaseUrl();
        this.parametersHeader = parametersHeader(properties, mapper);
    }

    String clientId() {
        return properties.getClientId();
    }

    String clientSecret() {
        return properties.getClientSecret();
    }

    public DashboardTokenService tokens() {
        return tokens;
    }

    public HttpResponse<InputStream> exchange(DashboardUser user, DashboardCall call) throws IOException {
        String token = tokens.token(user);
        HttpResponse<InputStream> response = send(call, token);
        if (response.statusCode() == 401) {
            response.body().close();
            tokens.invalidate(user, token);
            response = send(call, tokens.token(user));
        }
        return response;
    }

    public DashboardResponse exchangeBuffered(DashboardUser user, DashboardCall call) throws IOException {
        HttpResponse<InputStream> response = exchange(user, call);
        try (InputStream body = response.body()) {
            return new DashboardResponse(response.statusCode(),
                    response.headers().firstValue("Content-Type").orElse(null),
                    response.headers().firstValue("Content-Disposition").orElse(null),
                    body.readAllBytes());
        }
    }

    public DashboardResponse postAnonymous(String path, byte[] body, String contentType) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(escapeUnsafe(baseUrl + path)))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .header("Content-Type", contentType)
                .header("Accept", "application/json")
                .build();
        try {
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            return new DashboardResponse(response.statusCode(),
                    response.headers().firstValue("Content-Type").orElse(null),
                    response.headers().firstValue("Content-Disposition").orElse(null),
                    response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Dashboard call was interrupted", e);
        }
    }

    private HttpResponse<InputStream> send(DashboardCall call, String token) throws IOException {
        boolean hasBody = call.body() != null && call.body().length > 0;
        HttpRequest.Builder builder = HttpRequest.newBuilder(target(call.pathAndQuery()))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .method(call.method().toUpperCase(),
                        hasBody ? HttpRequest.BodyPublishers.ofByteArray(call.body()) : HttpRequest.BodyPublishers.noBody())
                .header("Authorization", "Bearer " + token);
        if (hasBody) {
            builder.header("Content-Type", isBlank(call.contentType()) ? "application/json" : call.contentType());
        }
        if (!isBlank(call.accept())) {
            builder.header("Accept", call.accept());
        }
        if (!isBlank(call.moduleCode())) {
            builder.header(MODULE_HEADER, call.moduleCode());
        }
        if (parametersHeader != null) {
            builder.header(PARAMETERS_HEADER, parametersHeader);
        }
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Dashboard call was interrupted", e);
        }
    }

    private URI target(String pathAndQuery) {
        String relative = pathAndQuery == null ? "" : pathAndQuery;
        while (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        return URI.create(escapeUnsafe(baseUrl + EMBED_PATH + relative));
    }

    static String escapeUnsafe(String uri) {
        StringBuilder result = new StringBuilder(uri.length());
        for (byte b : uri.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if (c <= 0x20 || c >= 0x7F || UNSAFE_URI_CHARS.indexOf(c) >= 0) {
                result.append('%')
                        .append(Character.toUpperCase(Character.forDigit(c >> 4, 16)))
                        .append(Character.toUpperCase(Character.forDigit(c & 0xF, 16)));
            } else {
                result.append((char) c);
            }
        }
        return result.toString();
    }

    private static String parametersHeader(OsosDashboardProperties properties, ObjectMapper mapper) {
        if (properties.getParameters().isEmpty()) {
            return null;
        }
        try {
            return mapper.writeValueAsString(properties.getParameters());
        } catch (IOException e) {
            throw new IllegalStateException("osos.dashboard.parameters cannot be written as JSON", e);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record DashboardCall(String method, String pathAndQuery, byte[] body, String contentType, String accept,
                                String moduleCode) {

        public static DashboardCall json(String method, String pathAndQuery, byte[] body, String moduleCode) {
            return new DashboardCall(method, pathAndQuery, body, "application/json", "application/json", moduleCode);
        }
    }
}
