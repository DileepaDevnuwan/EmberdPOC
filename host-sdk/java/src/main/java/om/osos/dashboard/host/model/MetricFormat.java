package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum MetricFormat {
    Number(0),
    Currency(1),
    Percent(2),
    Days(3),
    Ratio(4);

    private final int code;

    MetricFormat(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static MetricFormat fromCode(int code) {
        for (MetricFormat value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown MetricFormat code " + code);
    }
}
