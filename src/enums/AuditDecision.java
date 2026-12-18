package enums;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public enum AuditDecision {
    APPROVE("通过"),
    REJECT("驳回");
    private final String label;

    AuditDecision(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
