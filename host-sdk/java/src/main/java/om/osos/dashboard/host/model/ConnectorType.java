package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ConnectorType {
    PostgreSql(0),
    SqlServer(1),
    MySql(2);

    private final int code;

    ConnectorType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static ConnectorType fromCode(int code) {
        for (ConnectorType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown ConnectorType code " + code);
    }
}
