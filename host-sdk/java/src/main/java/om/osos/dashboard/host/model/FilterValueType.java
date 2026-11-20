package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum FilterValueType {
    String(0),
    Number(1),
    Boolean(2),
    Period(3),
    Dropdown(4);

    private final int code;

    FilterValueType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static FilterValueType fromCode(int code) {
        for (FilterValueType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown FilterValueType code " + code);
    }
}
