package om.osos.dashboard.host;

import java.nio.charset.StandardCharsets;

public record DashboardResponse(int status, String contentType, String contentDisposition, byte[] body) {

    public boolean isSuccess() {
        return status >= 200 && status < 300;
    }

    public String bodyAsString() {
        return body == null ? "" : new String(body, StandardCharsets.UTF_8);
    }
}
