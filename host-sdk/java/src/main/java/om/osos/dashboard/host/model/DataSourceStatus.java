package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DataSourceStatus {
    Untested(0),
    Connected(1),
    Failed(2);

    private final int code;

    DataSourceStatus(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DataSourceStatus fromCode(int code) {
        for (DataSourceStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DataSourceStatus code " + code);
    }
}
