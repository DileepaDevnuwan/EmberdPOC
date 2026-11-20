package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DataShape {
    Xy(0),
    Slice(1),
    Series(2),
    Scatter(3),
    Radar(4),
    Heatmap(5),
    Tree(6),
    Sankey(7),
    Ohlc(8),
    Geo(9),
    Table(10);

    private final int code;

    DataShape(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DataShape fromCode(int code) {
        for (DataShape value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DataShape code " + code);
    }
}
