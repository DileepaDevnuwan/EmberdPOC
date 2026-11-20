package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DataSourcePrincipalType {
    User(0),
    Role(1);

    private final int code;

    DataSourcePrincipalType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DataSourcePrincipalType fromCode(int code) {
        for (DataSourcePrincipalType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DataSourcePrincipalType code " + code);
    }
}
