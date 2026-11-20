package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FilterRequest(
        String code,
        String name,
        String displayName,
        String description,
        String moduleScope,
        FilterValueType valueType,
        String filterBehavior,
        String defaultStringValue,
        Double defaultNumberValue,
        Boolean defaultBoolValue,
        String defaultDropdownValue,
        String dropdownDatasetId,
        String dropdownSqlQuery,
        DateDefaultMode dateDefaultMode,
        String dateRelativePreset,
        String dateOffsetExpression,
        String dateCustomFrom,
        String dateCustomTo,
        Status status,
        String renderMode,
        String quickPresetsJson,
        String defaultPreset,
        String dateCustomFromAnchor,
        String dateCustomToAnchor,
        String dropdownValueField,
        String dropdownLabelField) {

    public static FilterRequest dropdown(String code, String name, String displayName, String datasetId,
                                         String valueField, String labelField) {
        return new FilterRequest(code, name, displayName, null, null, FilterValueType.Dropdown, "multiselect", null,
                null, null, null, datasetId, null, DateDefaultMode.None, null, null, null, null, Status.Active, null,
                null, null, null, null, valueField, labelField);
    }

    public static FilterRequest text(String code, String name, String displayName) {
        return new FilterRequest(code, name, displayName, null, null, FilterValueType.String, null, null, null, null,
                null, null, null, DateDefaultMode.None, null, null, null, null, Status.Active, null, null, null, null,
                null, null, null);
    }

    public FilterRequest withDescription(String description) {
        return new FilterRequest(code, name, displayName, description, moduleScope, valueType, filterBehavior,
                defaultStringValue, defaultNumberValue, defaultBoolValue, defaultDropdownValue, dropdownDatasetId,
                dropdownSqlQuery, dateDefaultMode, dateRelativePreset, dateOffsetExpression, dateCustomFrom,
                dateCustomTo, status, renderMode, quickPresetsJson, defaultPreset, dateCustomFromAnchor,
                dateCustomToAnchor, dropdownValueField, dropdownLabelField);
    }

    public FilterRequest withModuleScope(String moduleScope) {
        return new FilterRequest(code, name, displayName, description, moduleScope, valueType, filterBehavior,
                defaultStringValue, defaultNumberValue, defaultBoolValue, defaultDropdownValue, dropdownDatasetId,
                dropdownSqlQuery, dateDefaultMode, dateRelativePreset, dateOffsetExpression, dateCustomFrom,
                dateCustomTo, status, renderMode, quickPresetsJson, defaultPreset, dateCustomFromAnchor,
                dateCustomToAnchor, dropdownValueField, dropdownLabelField);
    }

    public FilterRequest withDefaultDropdownValue(String defaultDropdownValue) {
        return new FilterRequest(code, name, displayName, description, moduleScope, valueType, filterBehavior,
                defaultStringValue, defaultNumberValue, defaultBoolValue, defaultDropdownValue, dropdownDatasetId,
                dropdownSqlQuery, dateDefaultMode, dateRelativePreset, dateOffsetExpression, dateCustomFrom,
                dateCustomTo, status, renderMode, quickPresetsJson, defaultPreset, dateCustomFromAnchor,
                dateCustomToAnchor, dropdownValueField, dropdownLabelField);
    }
}
