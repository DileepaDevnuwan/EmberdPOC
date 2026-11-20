package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum LimitPolicy {
    None(0),
    TopN(1),
    Sample(2),
    Paginate(3);

    private final int code;

    LimitPolicy(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static LimitPolicy fromCode(int code) {
        for (LimitPolicy value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown LimitPolicy code " + code);
    }
}
