package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DatasetParameter(
        String parameterName,
        String displayName,
        String defaultValue,
        boolean isRequired) {
}
