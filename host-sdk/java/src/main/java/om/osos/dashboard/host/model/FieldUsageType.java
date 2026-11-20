package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum FieldUsageType {
    Metric(0),
    Dimension(1),
    Both(2);

    private final int code;

    FieldUsageType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static FieldUsageType fromCode(int code) {
        for (FieldUsageType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown FieldUsageType code " + code);
    }
}
