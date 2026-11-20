package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WidgetConfig(
        String labelField,
        String valueField,
        String groupByField,
        String aggregation,
        List<WidgetFilter> filters,
        Integer topN,
        String sortBy,
        String sortDir) {

    private static final ObjectMapper JSON = new ObjectMapper();

    public static WidgetConfig of(String labelField, String valueField, String aggregation) {
        return new WidgetConfig(labelField, valueField, labelField, aggregation, List.of(), 10, "value", "desc");
    }

    public WidgetConfig withGroupByField(String groupByField) {
        return new WidgetConfig(labelField, valueField, groupByField, aggregation, filters, topN, sortBy, sortDir);
    }

    public WidgetConfig withFilters(List<WidgetFilter> filters) {
        return new WidgetConfig(labelField, valueField, groupByField, aggregation, filters, topN, sortBy, sortDir);
    }

    public WidgetConfig withTopN(Integer topN) {
        return new WidgetConfig(labelField, valueField, groupByField, aggregation, filters, topN, sortBy, sortDir);
    }

    public WidgetConfig withSort(String sortBy, String sortDir) {
        return new WidgetConfig(labelField, valueField, groupByField, aggregation, filters, topN, sortBy, sortDir);
    }

    public String toJson() {
        try {
            return JSON.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Widget config cannot be written as JSON", e);
        }
    }
}
