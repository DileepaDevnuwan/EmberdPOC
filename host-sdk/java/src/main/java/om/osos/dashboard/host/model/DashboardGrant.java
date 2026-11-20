package om.osos.dashboard.host.model;

public final class DashboardGrant {

    public static final String VIEW = "100000";
    public static final String VIEW_EXPORT = "100010";
    public static final String EDIT = "110000";
    public static final String ALL = "111111";
    public static final String NONE = "000000";

    private DashboardGrant() {
    }

    public static String of(boolean view, boolean edit, boolean delete, boolean share, boolean export, boolean clone) {
        return bit(view) + bit(edit) + bit(delete) + bit(share) + bit(export) + bit(clone);
    }

    private static String bit(boolean value) {
        return value ? "1" : "0";
    }
}
