package om.osos.dashboard.host;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DashboardFile(byte[] content, String contentType, String fileName) {

    private static final Pattern FILENAME_STAR = Pattern.compile("filename\\*\\s*=\\s*(?i:utf-8)''([^;]+)");
    private static final Pattern FILENAME = Pattern.compile("filename\\s*=\\s*\"?([^\";]+)\"?");

    public static DashboardFile from(DashboardResponse response) {
        return new DashboardFile(response.body(), response.contentType(), fileName(response.contentDisposition()));
    }

    public int size() {
        return content == null ? 0 : content.length;
    }

    static String fileName(String disposition) {
        if (disposition == null) {
            return null;
        }
        Matcher star = FILENAME_STAR.matcher(disposition);
        if (star.find()) {
            return URLDecoder.decode(star.group(1).trim().replace("+", "%2B"), StandardCharsets.UTF_8);
        }
        Matcher plain = FILENAME.matcher(disposition);
        return plain.find() ? plain.group(1).trim() : null;
    }
}
