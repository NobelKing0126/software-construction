package entity;

import java.time.LocalDateTime;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class OperationLogRecord {
    private String logId;
    private String username;
    private LocalDateTime operateTime;
    private String methodFullName;
    private String operationDesc;
    private String params;
    private String resultInfo;
    private String exceptionMsg;

    public OperationLogRecord() {
    }

    public OperationLogRecord(String logId, String username, LocalDateTime operateTime,
            String methodFullName, String operationDesc, String params,
            String resultInfo, String exceptionMsg) {
        this.logId = logId;
        this.username = username;
        this.operateTime = operateTime;
        this.methodFullName = methodFullName;
        this.operationDesc = operationDesc;
        this.params = params;
        this.resultInfo = resultInfo;
        this.exceptionMsg = exceptionMsg;
    }

    public String getLogId() {
        return logId;
    }

    public void setLogId(String logId) {
        this.logId = logId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public LocalDateTime getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }

    public String getMethodFullName() {
        return methodFullName;
    }

    public void setMethodFullName(String methodFullName) {
        this.methodFullName = methodFullName;
    }

    public String getOperationDesc() {
        return operationDesc;
    }

    public void setOperationDesc(String operationDesc) {
        this.operationDesc = operationDesc;
    }

    public String getParams() {
        return params;
    }

    public void setParams(String params) {
        this.params = params;
    }

    public String getResultInfo() {
        return resultInfo;
    }

    public void setResultInfo(String resultInfo) {
        this.resultInfo = resultInfo;
    }

    public String getExceptionMsg() {
        return exceptionMsg;
    }

    public void setExceptionMsg(String exceptionMsg) {
        this.exceptionMsg = exceptionMsg;
    }

    @Override
    public String toString() {
        return "OperationLogRecord{logId='" + logId + '\''
                + ", username='" + username + '\''
                + ", operateTime=" + operateTime
                + ", methodFullName='" + methodFullName + '\''
                + ", operationDesc='" + operationDesc + '\''
                + ", params='" + params + '\''
                + ", resultInfo='" + resultInfo + '\''
                + ", exceptionMsg='" + exceptionMsg + '\''
                + '}';
    }
}
