package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DateDefaultMode {
    None(0),
    Today(1),
    RelativeRange(2),
    Offset(3),
    CustomFixed(4);

    private final int code;

    DateDefaultMode(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DateDefaultMode fromCode(int code) {
        for (DateDefaultMode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DateDefaultMode code " + code);
    }
}
