package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SeedConnection(String key, String code, @JsonProperty("new") SeedNewConnection newConnection) {

    public static SeedConnection existing(String key, String code) {
        return new SeedConnection(key, code, null);
    }

    public static SeedConnection create(String key, SeedNewConnection connection) {
        return new SeedConnection(key, null, connection);
    }
}
