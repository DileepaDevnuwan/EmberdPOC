package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SeedNewConnection(
        String code,
        String name,
        String type,
        String host,
        Integer port,
        String database,
        String username,
        String password,
        String sslMode) {

    public static SeedNewConnection of(String code, String name, ConnectorType type, String host, Integer port,
                                       String database, String username, String password) {
        return new SeedNewConnection(code, name, type.name(), host, port, database, username, password, null);
    }

    public SeedNewConnection withSslMode(String sslMode) {
        return new SeedNewConnection(code, name, type, host, port, database, username, password, sslMode);
    }

    @Override
    public String toString() {
        return "SeedNewConnection[code=" + code + ", name=" + name + ", type=" + type + ", host=" + host
                + ", port=" + port + ", database=" + database + "]";
    }
}
