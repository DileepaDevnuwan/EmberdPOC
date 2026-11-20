package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WidgetRequest(
        String dashboardId,
        String title,
        String chartTemplateCode,
        WidgetMode widgetMode,
        String queryId,
        String datasetDefinitionId,
        String widgetConfigJson,
        String widgetFormatJson,
        String metricId,
        String dimensionField,
        boolean drillDownEnabled,
        List<Object> drillConfigs,
        String hierarchyId,
        List<String> allowedPivotHierarchies,
        boolean allowMultiAxis,
        boolean allowCommonFilter,
        Integer limit,
        Integer refreshIntervalSeconds) {

    public static WidgetRequest raw(String dashboardId, String title, String chartTemplateCode, String datasetId,
                                    WidgetConfig config) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, WidgetMode.Raw, null, datasetId,
                config == null ? null : config.toJson(), null, null, null, false, null, null, null, false, true,
                config == null ? null : config.topN(), null);
    }

    public static WidgetRequest metric(String dashboardId, String title, String chartTemplateCode, String metricId,
                                       String dimensionField) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, WidgetMode.Metric, null, null, null, null,
                metricId, dimensionField, false, null, null, null, false, true, null, null);
    }

    public WidgetRequest withTitle(String title) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, widgetMode, queryId, datasetDefinitionId,
                widgetConfigJson, widgetFormatJson, metricId, dimensionField, drillDownEnabled, drillConfigs,
                hierarchyId, allowedPivotHierarchies, allowMultiAxis, allowCommonFilter, limit,
                refreshIntervalSeconds);
    }

    public WidgetRequest withFormatJson(String widgetFormatJson) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, widgetMode, queryId, datasetDefinitionId,
                widgetConfigJson, widgetFormatJson, metricId, dimensionField, drillDownEnabled, drillConfigs,
                hierarchyId, allowedPivotHierarchies, allowMultiAxis, allowCommonFilter, limit,
                refreshIntervalSeconds);
    }

    public WidgetRequest withLimit(Integer limit) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, widgetMode, queryId, datasetDefinitionId,
                widgetConfigJson, widgetFormatJson, metricId, dimensionField, drillDownEnabled, drillConfigs,
                hierarchyId, allowedPivotHierarchies, allowMultiAxis, allowCommonFilter, limit,
                refreshIntervalSeconds);
    }

    public WidgetRequest withRefreshIntervalSeconds(Integer refreshIntervalSeconds) {
        return new WidgetRequest(dashboardId, title, chartTemplateCode, widgetMode, queryId, datasetDefinitionId,
                widgetConfigJson, widgetFormatJson, metricId, dimensionField, drillDownEnabled, drillConfigs,
                hierarchyId, allowedPivotHierarchies, allowMultiAxis, allowCommonFilter, limit,
                refreshIntervalSeconds);
    }
}
