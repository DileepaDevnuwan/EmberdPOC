package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum WidgetMode {
    Raw(0),
    Metric(1);

    private final int code;

    WidgetMode(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static WidgetMode fromCode(int code) {
        for (WidgetMode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown WidgetMode code " + code);
    }
}
