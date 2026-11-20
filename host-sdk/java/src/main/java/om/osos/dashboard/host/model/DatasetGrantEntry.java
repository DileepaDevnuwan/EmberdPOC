package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DatasetGrantEntry(
        String datasetDefinitionId,
        DatasetAccessLevel level,
        String rowRuleColumn,
        String rowRuleAttribute,
        List<String> hiddenColumns) {

    public static DatasetGrantEntry use(String datasetDefinitionId) {
        return new DatasetGrantEntry(datasetDefinitionId, DatasetAccessLevel.Use, null, null, List.of());
    }

    public DatasetGrantEntry withLevel(DatasetAccessLevel level) {
        return new DatasetGrantEntry(datasetDefinitionId, level, rowRuleColumn, rowRuleAttribute, hiddenColumns);
    }

    public DatasetGrantEntry withRowRule(String rowRuleColumn, String rowRuleAttribute) {
        return new DatasetGrantEntry(datasetDefinitionId, level, rowRuleColumn, rowRuleAttribute, hiddenColumns);
    }

    public DatasetGrantEntry withHiddenColumns(List<String> hiddenColumns) {
        return new DatasetGrantEntry(datasetDefinitionId, level, rowRuleColumn, rowRuleAttribute, hiddenColumns);
    }
}
