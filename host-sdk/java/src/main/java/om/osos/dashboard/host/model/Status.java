package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Status {
    Active(0),
    Inactive(1),
    Removed(2),
    Hide(3),
    Reject(4),
    Ended(5),
    Deprecated(6),
    Archived(7),
    Purged(8),
    Draft(9),
    Approved(10),
    Terminated(11),
    Amended(12),
    Renewed(13),
    Addended(14),
    Extended(15),
    Superseded(16),
    TerminationApproved(17),
    AutoCancelled(18),
    NotConfigured(19),
    Cancelled(20),
    Pending(21),
    ReferBack(22),
    Completed(23),
    Linked(24),
    Confirmed(25);

    private final int code;

    Status(int code) {
        this.code = code;
    }

    @JsonValue
    public int code() {
        return code;
    }

    @JsonCreator
    public static Status fromCode(int code) {
        for (Status value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown Status code " + code);
    }
}
