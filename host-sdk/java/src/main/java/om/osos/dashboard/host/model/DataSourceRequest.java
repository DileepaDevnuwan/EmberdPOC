package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DataSourceRequest(
        String name,
        ConnectorType type,
        String host,
        Integer port,
        String database,
        String username,
        String password,
        DataSourceSslMode sslMode,
        Integer commandTimeoutSeconds,
        Integer rowLimit) {

    public static DataSourceRequest postgreSql(String name, String host, Integer port, String database,
                                               String username, String password) {
        return new DataSourceRequest(name, ConnectorType.PostgreSql, host, port, database, username, password,
                DataSourceSslMode.Preferred, 300, 100000);
    }

    public static DataSourceRequest sqlServer(String name, String host, Integer port, String database,
                                              String username, String password) {
        return new DataSourceRequest(name, ConnectorType.SqlServer, host, port, database, username, password,
                DataSourceSslMode.Preferred, 300, 100000);
    }

    public DataSourceRequest withSslMode(DataSourceSslMode sslMode) {
        return new DataSourceRequest(name, type, host, port, database, username, password, sslMode,
                commandTimeoutSeconds, rowLimit);
    }

    public DataSourceRequest withLimits(int commandTimeoutSeconds, int rowLimit) {
        return new DataSourceRequest(name, type, host, port, database, username, password, sslMode,
                commandTimeoutSeconds, rowLimit);
    }

    @Override
    public String toString() {
        return "DataSourceRequest[name=" + name + ", type=" + type + ", host=" + host + ", port=" + port
                + ", database=" + database + "]";
    }
}
