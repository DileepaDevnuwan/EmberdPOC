package om.osos.dashboard.host;

import java.util.List;
import java.util.StringJoiner;

public final class QueryString {

    private final StringJoiner parts = new StringJoiner("&");

    private QueryString() {
    }

    public static QueryString create() {
        return new QueryString();
    }

    public QueryString add(String name, Object value) {
        if (value == null || (value instanceof String text && text.isBlank())) {
            return this;
        }
        parts.add(name + "=" + PageQuery.encode(String.valueOf(value)));
        return this;
    }

    public QueryString addAll(String name, List<String> values) {
        if (values != null) {
            values.forEach(value -> add(name, value));
        }
        return this;
    }

    public QueryString page(PageQuery page) {
        String odata = (page == null ? PageQuery.firstPage() : page).toQueryString();
        if (!odata.isEmpty()) {
            parts.add(odata);
        }
        return this;
    }

    public QueryString dropdown(DropdownQuery options) {
        if (options != null) {
            add("valueField", options.valueField());
            add("labelField", options.labelField());
            add("search", options.search());
            add("skip", options.skip());
            add("take", options.take());
            addAll("values", options.values());
        }
        return this;
    }

    public String appendTo(String path) {
        String query = parts.toString();
        return query.isEmpty() ? path : path + "?" + query;
    }

    @Override
    public String toString() {
        return parts.toString();
    }
}
