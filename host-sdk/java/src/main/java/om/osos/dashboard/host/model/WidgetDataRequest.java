package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WidgetDataRequest(
        List<WidgetFilter> runtimeFilters,
        int page,
        int pageSize,
        boolean preview) {

    public static WidgetDataRequest all() {
        return new WidgetDataRequest(List.of(), 1, 0, false);
    }

    public static WidgetDataRequest filtered(List<WidgetFilter> runtimeFilters) {
        return new WidgetDataRequest(runtimeFilters, 1, 0, false);
    }

    public WidgetDataRequest withPage(int page, int pageSize) {
        return new WidgetDataRequest(runtimeFilters, page, pageSize, preview);
    }
}
