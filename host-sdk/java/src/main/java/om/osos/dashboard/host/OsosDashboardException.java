package om.osos.dashboard.host;

import java.nio.charset.StandardCharsets;

public class OsosDashboardException extends RuntimeException {

    private final int status;
    private final byte[] body;
    private final String contentType;

    public OsosDashboardException(int status, String message, byte[] body, String contentType) {
        super(message);
        this.status = status;
        this.body = body == null ? new byte[0] : body;
        this.contentType = contentType;
    }

    public OsosDashboardException(int status, String message) {
        this(status, message, null, null);
    }

    public int getStatus() {
        return status;
    }

    public byte[] getBody() {
        return body.clone();
    }

    public String getBodyAsString() {
        return new String(body, StandardCharsets.UTF_8);
    }

    public String getContentType() {
        return contentType;
    }
}
