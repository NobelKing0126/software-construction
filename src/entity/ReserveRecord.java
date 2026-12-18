package entity;

import enums.ReserveStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
@Getter
@Setter
@NoArgsConstructor
@ToString
public class ReserveRecord {
    private String recordId;
    private String resourceId;
    private String applicantUsername;
    private LocalDateTime applyTime;
    private LocalDateTime reserveStartTime;
    private LocalDateTime reserveEndTime;
    private ReserveStatus status;
    private String remark;
    private String rejectReason = "";
    private LocalDateTime auditTime;

    public ReserveRecord(String recordId, String resourceId, String applicantUsername,
                         LocalDateTime applyTime, LocalDateTime reserveStartTime,
                         LocalDateTime reserveEndTime, ReserveStatus status, String remark) {
        this.recordId = recordId;
        this.resourceId = resourceId;
        this.applicantUsername = applicantUsername;
        this.applyTime = applyTime;
        this.reserveStartTime = reserveStartTime;
        this.reserveEndTime = reserveEndTime;
        this.status = status;
        this.remark = remark;
    }
}
