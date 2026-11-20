package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DatasetAccessLevel {
    Use(0),
    Manage(1),
    Owner(2);

    private final int code;

    DatasetAccessLevel(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DatasetAccessLevel fromCode(int code) {
        for (DatasetAccessLevel value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DatasetAccessLevel code " + code);
    }
}
