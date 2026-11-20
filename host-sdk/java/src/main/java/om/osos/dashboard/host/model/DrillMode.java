package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DrillMode {
    SingleHierarchy(0),
    Pivot(1),
    MultiAxis(2);

    private final int code;

    DrillMode(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DrillMode fromCode(int code) {
        for (DrillMode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DrillMode code " + code);
    }
}
