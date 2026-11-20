package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DashboardPublishState {
    Draft(0),
    Published(1);

    private final int code;

    DashboardPublishState(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DashboardPublishState fromCode(int code) {
        for (DashboardPublishState value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DashboardPublishState code " + code);
    }
}
