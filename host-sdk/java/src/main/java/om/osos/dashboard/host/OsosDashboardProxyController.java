package om.osos.dashboard.host;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpResponse;
import om.osos.dashboard.host.DashboardGateway.DashboardCall;

public class OsosDashboardProxyController {

    private final DashboardGateway gateway;
    private final OsosDashboardUserProvider users;
    private final String routePrefix;

    public OsosDashboardProxyController(DashboardGateway gateway, OsosDashboardUserProvider users, String routePrefix) {
        this.gateway = gateway;
        this.users = users;
        this.routePrefix = routePrefix;
    }

    public void forward(HttpServletRequest request, HttpServletResponse response) throws IOException {
        DashboardUser user;
        try {
            user = users.currentUser(request);
        } catch (IllegalArgumentException e) {
            writeError(response, 400, e.getMessage());
            return;
        }
        if (user == null) {
            writeError(response, 401, "Not signed in");
            return;
        }
        byte[] body = request.getInputStream().readAllBytes();
        String query = request.getQueryString();
        DashboardCall call = new DashboardCall(
                request.getMethod(),
                remainingPath(request) + (query == null ? "" : "?" + query),
                body.length == 0 ? null : body,
                request.getContentType(),
                request.getHeader("Accept"),
                request.getHeader(DashboardGateway.MODULE_HEADER));
        HttpResponse<InputStream> upstream;
        try {
            upstream = gateway.exchange(user, call);
        } catch (OsosDashboardException e) {
            write(response, e.getStatus(), e.getContentType(), null, e.getBody(), e.getMessage());
            return;
        } catch (IOException e) {
            writeError(response, 502, "Dashboard service is not reachable");
            return;
        }
        try (InputStream in = upstream.body()) {
            response.setStatus(upstream.statusCode());
            upstream.headers().firstValue("Content-Type").ifPresent(response::setContentType);
            upstream.headers().firstValue("Content-Disposition")
                    .ifPresent(value -> response.setHeader("Content-Disposition", value));
            in.transferTo(response.getOutputStream());
        }
    }

    private String remainingPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String start = request.getContextPath() + routePrefix;
        String path = uri.startsWith(start) ? uri.substring(start.length()) : "";
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        return path;
    }

    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        write(response, status, null, null, null, message);
    }

    private static void write(HttpServletResponse response, int status, String contentType, String disposition,
                              byte[] body, String message) throws IOException {
        response.setStatus(status);
        if (body != null && body.length > 0) {
            if (contentType != null) {
                response.setContentType(contentType);
            }
            if (disposition != null) {
                response.setHeader("Content-Disposition", disposition);
            }
            response.getOutputStream().write(body);
            return;
        }
        response.setContentType("application/json");
        response.getOutputStream().write(OsosDashboardExceptionHandler.errorJson(message));
    }
}
