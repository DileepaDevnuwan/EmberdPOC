package om.osos.dashboard.host;

import java.util.List;

public record DropdownQuery(String valueField, String labelField, String search, Integer skip, Integer take,
                            List<String> values) {

    public DropdownQuery {
        values = values == null ? List.of() : List.copyOf(values);
    }

    public static DropdownQuery page(int skip, int take) {
        return new DropdownQuery(null, null, null, skip, take, null);
    }

    public static DropdownQuery fields(String valueField, String labelField) {
        return new DropdownQuery(valueField, labelField, null, null, null, null);
    }

    public DropdownQuery withFields(String valueField, String labelField) {
        return new DropdownQuery(valueField, labelField, search, skip, take, values);
    }

    public DropdownQuery withSearch(String search) {
        return new DropdownQuery(valueField, labelField, search, skip, take, values);
    }

    public DropdownQuery withPage(int skip, int take) {
        return new DropdownQuery(valueField, labelField, search, skip, take, values);
    }

    public DropdownQuery withValues(List<String> values) {
        return new DropdownQuery(valueField, labelField, search, skip, take, values);
    }
}
