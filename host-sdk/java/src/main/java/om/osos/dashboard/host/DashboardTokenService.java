package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DashboardTokenService {

    private static final Logger log = LoggerFactory.getLogger(DashboardTokenService.class);
    private static final int LOCK_STRIPES = 64;

    private final OsosDashboardProperties properties;
    private final HttpClient http;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final Map<String, CachedToken> cache = new ConcurrentHashMap<>();
    private final Object[] locks = new Object[LOCK_STRIPES];

    public DashboardTokenService(OsosDashboardProperties properties, HttpClient http, ObjectMapper mapper) {
        this(properties, http, mapper, Clock.systemUTC());
    }

    DashboardTokenService(OsosDashboardProperties properties, HttpClient http, ObjectMapper mapper, Clock clock) {
        if (isBlank(properties.getClientId()) || isBlank(properties.getClientSecret())) {
            throw new IllegalStateException("osos.dashboard.client-id and osos.dashboard.client-secret are required");
        }
        this.properties = properties;
        this.http = http;
        this.mapper = mapper;
        this.clock = clock;
        for (int i = 0; i < LOCK_STRIPES; i++) {
            locks[i] = new Object();
        }
    }

    public String token(DashboardUser user) {
        String key = cacheKey(user);
        CachedToken cached = cache.get(key);
        if (isFresh(cached)) {
            return cached.token();
        }
        synchronized (locks[Math.floorMod(key.hashCode(), LOCK_STRIPES)]) {
            cached = cache.get(key);
            if (isFresh(cached)) {
                return cached.token();
            }
            DashboardToken issued = issue(user);
            Instant now = clock.instant();
            cache.values().removeIf(entry -> !entry.expiresAt().isAfter(now));
            cache.put(key, new CachedToken(issued.token(), issued.expiresAt()));
            return issued.token();
        }
    }

    public void invalidate(DashboardUser user, String token) {
        cache.computeIfPresent(cacheKey(user), (key, entry) -> entry.token().equals(token) ? null : entry);
    }

    public void invalidateAll() {
        cache.clear();
    }

    private boolean isFresh(CachedToken cached) {
        return cached != null
                && cached.expiresAt().minusSeconds(properties.getTokenRefreshSeconds()).isAfter(clock.instant());
    }

    public DashboardToken issue(DashboardUser user) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(properties.normalizedBaseUrl() + "/api/v1/embed/token"))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(tokenRequestBody(user)))
                .build();
        HttpResponse<byte[]> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard token request failed: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OsosDashboardException(502, "Dashboard token request was interrupted");
        }
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            String contentType = response.headers().firstValue("Content-Type").orElse(null);
            log.warn("Dashboard token request for user '{}' was rejected with status {}", user.id(), status);
            throw new OsosDashboardException(status == 400 ? 400 : 502,
                    "Dashboard token request was rejected with status " + status, response.body(), contentType);
        }
        JsonNode body;
        try {
            body = mapper.readTree(response.body());
        } catch (IOException e) {
            throw new OsosDashboardException(502, "Dashboard token response is not valid JSON");
        }
        String token = body.path("token").asText(null);
        if (isBlank(token)) {
            throw new OsosDashboardException(502, "Dashboard token response has no token");
        }
        String warning = body.path("warning").asText(null);
        if (!isBlank(warning)) {
            log.warn("Dashboard token warning: {}", warning);
        }
        return new DashboardToken(token, parseExpiry(body.path("expiresAt").asText(null)), isBlank(warning) ? null : warning);
    }

    private byte[] tokenRequestBody(DashboardUser user) {
        ObjectNode body = mapper.createObjectNode();
        body.put("clientId", properties.getClientId());
        body.put("clientSecret", properties.getClientSecret());
        if (user.tenantId() != null) {
            body.put("tenantId", user.tenantId());
        }
        ObjectNode userNode = body.putObject("user");
        userNode.put("id", user.id());
        userNode.put("email", user.email());
        userNode.put("fullName", user.fullName());
        ArrayNode roles = userNode.putArray("roles");
        user.roles().forEach(roles::add);
        ArrayNode capabilities = userNode.putArray("capabilities");
        user.capabilities().forEach(capabilities::add);
        if (!user.attributes().isEmpty()) {
            ObjectNode attributes = userNode.putObject("attributes");
            user.attributes().forEach((name, values) -> {
                ArrayNode list = attributes.putArray(name);
                values.forEach(list::add);
            });
        }
        if (!properties.getParameters().isEmpty()) {
            ObjectNode parameters = body.putObject("parameters");
            properties.getParameters().forEach(parameters::put);
        }
        try {
            return mapper.writeValueAsBytes(body);
        } catch (IOException e) {
            throw new IllegalStateException("Could not build the Dashboard token request");
        }
    }

    private Instant parseExpiry(String value) {
        if (isBlank(value)) {
            return clock.instant().plus(Duration.ofMinutes(5));
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException e) {
            return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
        }
    }

    private static String cacheKey(DashboardUser user) {
        return (user.tenantId() == null ? "" : user.tenantId()) + "|" + user.id() + "|"
                + Objects.hash(user.roles(), user.capabilities(), new TreeMap<>(user.attributes()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record CachedToken(String token, Instant expiresAt) {
    }
}
