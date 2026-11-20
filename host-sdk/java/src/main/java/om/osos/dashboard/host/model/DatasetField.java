package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DatasetField(
        String id,
        String fieldName,
        String displayName,
        String dataType,
        String usageType,
        boolean xAxis,
        boolean yAxis,
        boolean zAxis,
        List<String> allowedOperators) {

    public static DatasetField dimension(String fieldName, String displayName, FieldDataType dataType) {
        return new DatasetField(null, fieldName, displayName, saveName(dataType), FieldUsageType.Dimension.name(),
                true, false, false, List.of("=", "!=", "in"));
    }

    public static DatasetField metric(String fieldName, String displayName, FieldDataType dataType) {
        return new DatasetField(null, fieldName, displayName, saveName(dataType), FieldUsageType.Metric.name(),
                false, true, false, List.of("=", ">", "<", ">=", "<="));
    }

    public DatasetField withId(String id) {
        return new DatasetField(id, fieldName, displayName, dataType, usageType, xAxis, yAxis, zAxis,
                allowedOperators);
    }

    public DatasetField withOperators(List<String> allowedOperators) {
        return new DatasetField(id, fieldName, displayName, dataType, usageType, xAxis, yAxis, zAxis,
                allowedOperators);
    }

    static String saveName(FieldDataType dataType) {
        return dataType == FieldDataType.Json ? "JSON" : dataType.name();
    }
}
