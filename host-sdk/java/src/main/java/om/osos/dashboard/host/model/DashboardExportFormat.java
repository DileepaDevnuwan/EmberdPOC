package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DashboardExportFormat {
    Excel(0),
    Pdf(1),
    Png(2);

    private final int code;

    DashboardExportFormat(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static DashboardExportFormat fromCode(int code) {
        for (DashboardExportFormat value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown DashboardExportFormat code " + code);
    }
}
