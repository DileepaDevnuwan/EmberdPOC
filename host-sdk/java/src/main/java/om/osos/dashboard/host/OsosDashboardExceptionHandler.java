package om.osos.dashboard.host;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class OsosDashboardExceptionHandler {

    private static final ObjectMapper JSON = new ObjectMapper();

    @ExceptionHandler(OsosDashboardException.class)
    public ResponseEntity<byte[]> handle(OsosDashboardException exception) {
        byte[] body = exception.getBody();
        if (body.length > 0) {
            ResponseEntity.BodyBuilder builder = ResponseEntity.status(exception.getStatus());
            if (exception.getContentType() != null) {
                builder.header(HttpHeaders.CONTENT_TYPE, exception.getContentType());
            }
            return builder.body(body);
        }
        return ResponseEntity.status(exception.getStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorJson(exception.getMessage()));
    }

    static byte[] errorJson(String message) {
        try {
            return JSON.writeValueAsBytes(Map.of("message", message == null ? "" : message));
        } catch (JsonProcessingException e) {
            return "{}".getBytes();
        }
    }
}
