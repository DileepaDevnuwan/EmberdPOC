package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DatasetDbProvider {
    PostgreSQL(0),
    SqlServer(1),
    MySql(2);

    private final int code;

    DatasetDbProvider(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DatasetDbProvider fromCode(int code) {
        for (DatasetDbProvider value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DatasetDbProvider code " + code);
    }
}
