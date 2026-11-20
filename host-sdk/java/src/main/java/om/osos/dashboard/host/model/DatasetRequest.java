package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DatasetRequest(
        String id,
        String code,
        String name,
        String description,
        String moduleScope,
        DataSourceType dataSourceType,
        String sourceDatasetId,
        String connectionString,
        String sqlQuery,
        boolean isActive,
        List<DatasetField> fields,
        Status status,
        DatasetDbProvider dbProvider,
        String dataSourceId,
        String queryDesignJson,
        List<DatasetParameter> parameters) {

    public static DatasetRequest directSql(String code, String name, String dataSourceId, String sqlQuery,
                                           List<DatasetField> fields) {
        return new DatasetRequest(null, code, name, null, null, DataSourceType.DirectSql, null, null, sqlQuery, true,
                fields, Status.Active, null, dataSourceId, null, List.of());
    }

    public DatasetRequest withId(String id) {
        return new DatasetRequest(id, code, name, description, moduleScope, dataSourceType, sourceDatasetId,
                connectionString, sqlQuery, isActive, fields, status, dbProvider, dataSourceId, queryDesignJson,
                parameters);
    }

    public DatasetRequest withDescription(String description) {
        return new DatasetRequest(id, code, name, description, moduleScope, dataSourceType, sourceDatasetId,
                connectionString, sqlQuery, isActive, fields, status, dbProvider, dataSourceId, queryDesignJson,
                parameters);
    }

    public DatasetRequest withModuleScope(String moduleScope) {
        return new DatasetRequest(id, code, name, description, moduleScope, dataSourceType, sourceDatasetId,
                connectionString, sqlQuery, isActive, fields, status, dbProvider, dataSourceId, queryDesignJson,
                parameters);
    }

    public DatasetRequest withParameters(List<DatasetParameter> parameters) {
        return new DatasetRequest(id, code, name, description, moduleScope, dataSourceType, sourceDatasetId,
                connectionString, sqlQuery, isActive, fields, status, dbProvider, dataSourceId, queryDesignJson,
                parameters);
    }
}
