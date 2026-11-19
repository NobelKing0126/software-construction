package entity;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public enum ReserveStatus {
    PENDING,
    PASS,
    REJECT,
    CANCEL;

    public boolean canTransitionTo(ReserveStatus next) {
        return this == PENDING && (next == PASS || next == REJECT || next == CANCEL)
                || this == PASS && next == CANCEL;
    }
}
