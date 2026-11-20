package om.osos.dashboard.host;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.StringJoiner;

public record PageQuery(Integer top, Integer skip, boolean count, String filter, String orderBy, String jsonFilter) {

    public PageQuery(Integer top, Integer skip, boolean count, String filter, String orderBy) {
        this(top, skip, count, filter, orderBy, null);
    }

    public static PageQuery of(int top, int skip) {
        return new PageQuery(top, skip, true, null, null, null);
    }

    public static PageQuery firstPage() {
        return of(50, 0);
    }

    public PageQuery withFilter(String filter) {
        return new PageQuery(top, skip, count, filter, orderBy, jsonFilter);
    }

    public PageQuery withOrderBy(String orderBy) {
        return new PageQuery(top, skip, count, filter, orderBy, jsonFilter);
    }

    public PageQuery withJsonFilter(String jsonFilter) {
        return new PageQuery(top, skip, count, filter, orderBy, jsonFilter);
    }

    String toQueryString() {
        StringJoiner query = new StringJoiner("&");
        if (top != null) {
            query.add("$top=" + top);
        }
        if (skip != null) {
            query.add("$skip=" + skip);
        }
        if (count) {
            query.add("$count=true");
        }
        if (filter != null && !filter.isBlank()) {
            query.add("$filter=" + encode(filter));
        }
        if (orderBy != null && !orderBy.isBlank()) {
            query.add("$orderby=" + encode(orderBy));
        }
        if (jsonFilter != null && !jsonFilter.isBlank()) {
            query.add("$jsonFilter=" + encode(jsonFilter));
        }
        return query.toString();
    }

    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
