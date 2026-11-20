package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ExportRequest(
        DashboardExportFormat format,
        boolean fullDashboard,
        List<String> widgetIds,
        List<WidgetFilter> runtimeFilters,
        Map<String, List<WidgetFilter>> widgetFilters,
        List<Map<String, String>> filterSummary,
        Map<String, Object> excel,
        Map<String, Object> pdf,
        Map<String, Object> png,
        List<Map<String, String>> widgetImages,
        String language) {

    public static ExportRequest fullDashboard(DashboardExportFormat format) {
        return new ExportRequest(format, true, null, List.of(), null, null, null, null, null, null, null);
    }

    public static ExportRequest widgets(DashboardExportFormat format, List<String> widgetIds) {
        return new ExportRequest(format, false, widgetIds, List.of(), null, null, null, null, null, null, null);
    }

    public ExportRequest withRuntimeFilters(List<WidgetFilter> runtimeFilters) {
        return new ExportRequest(format, fullDashboard, widgetIds, runtimeFilters, widgetFilters, filterSummary,
                excel, pdf, png, widgetImages, language);
    }

    public ExportRequest withFilterSummary(List<Map<String, String>> filterSummary) {
        return new ExportRequest(format, fullDashboard, widgetIds, runtimeFilters, widgetFilters, filterSummary,
                excel, pdf, png, widgetImages, language);
    }

    public ExportRequest withPdf(String paperSize, String orientation) {
        return new ExportRequest(format, fullDashboard, widgetIds, runtimeFilters, widgetFilters, filterSummary,
                excel, Map.of("paperSize", paperSize, "orientation", orientation), png, widgetImages, language);
    }

    public ExportRequest withExcel(boolean embedCharts) {
        return new ExportRequest(format, fullDashboard, widgetIds, runtimeFilters, widgetFilters, filterSummary,
                Map.of("embedCharts", embedCharts), pdf, png, widgetImages, language);
    }

    public ExportRequest withLanguage(String language) {
        return new ExportRequest(format, fullDashboard, widgetIds, runtimeFilters, widgetFilters, filterSummary,
                excel, pdf, png, widgetImages, language);
    }
}
