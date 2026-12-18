package enums;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public enum ReserveQueryField {
    RESOURCE_ID("资源 ID"),
    APPLICANT("申请人"),
    STATUS("预约状态");
    private final String label;

    ReserveQueryField(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
