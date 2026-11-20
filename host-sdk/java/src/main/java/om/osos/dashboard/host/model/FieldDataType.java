package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum FieldDataType {
    String(0),
    Number(1),
    Boolean(2),
    DateTime(3),
    Date(4),
    Json(5),
    Guid(6);

    private final int code;

    FieldDataType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static FieldDataType fromCode(int code) {
        for (FieldDataType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown FieldDataType code " + code);
    }
}
