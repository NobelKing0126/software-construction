package entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"params", "resultInfo", "exceptionMsg"})
public class OperationLogRecord {
    private String logId;
    @Setter
    private String username;
    private LocalDateTime operateTime;
    private String methodFullName;
    private String operationDesc;
    @Setter
    private String params;
    private String resultInfo;
    private String exceptionMsg;
}
