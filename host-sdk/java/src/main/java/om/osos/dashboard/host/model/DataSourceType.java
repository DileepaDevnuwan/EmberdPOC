package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DataSourceType {
    OwnDataset(0),
    DirectSql(1),
    ApiEndpoint(2),
    CustomFile(3);

    private final int code;

    DataSourceType(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DataSourceType fromCode(int code) {
        for (DataSourceType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DataSourceType code " + code);
    }
}
