package om.osos.dashboard.host;

import java.time.Instant;

public record DashboardToken(String token, Instant expiresAt, String warning) {

    @Override
    public String toString() {
        return "DashboardToken[expiresAt=" + expiresAt + ", warning=" + warning + "]";
    }
}
