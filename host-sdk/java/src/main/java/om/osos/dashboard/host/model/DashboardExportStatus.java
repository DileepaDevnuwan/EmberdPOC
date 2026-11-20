package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DashboardExportStatus {
    Queued(0),
    Running(1),
    Completed(2),
    Failed(3),
    Denied(4),
    Rejected(5),
    Expired(6);

    private final int code;

    DashboardExportStatus(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DashboardExportStatus fromCode(int code) {
        for (DashboardExportStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DashboardExportStatus code " + code);
    }
}
