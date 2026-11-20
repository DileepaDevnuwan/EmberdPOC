package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DataSourceSslMode {
    Preferred(0),
    Required(1),
    Disabled(2);

    private final int code;

    DataSourceSslMode(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DataSourceSslMode fromCode(int code) {
        for (DataSourceSslMode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DataSourceSslMode code " + code);
    }
}
