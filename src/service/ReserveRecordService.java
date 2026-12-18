package service;

import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import entity.UserReserveStatDTO;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public interface ReserveRecordService {
    void requireStudentAccess(User user);

    void requireAdminReserveAccess(User user);

    Result<ReserveRecord> submitReserve(User user, String resourceId,
                                        LocalDateTime start, LocalDateTime end, String remark);

    Result<List<ReserveRecord>> queryMyReserves(User user);

    Result<ReserveRecord> cancelReserve(User user, String recordId);

    Result<List<ReserveRecord>> queryAllReserves(User user);

    Result<List<ReserveRecord>> queryPendingReserves(User user);

    Result<ReserveRecord> auditReserve(User user, String recordId, AuditDecision decision,
                                       String rejectReason);

    Result<List<ReserveRecord>> queryReserves(User user, ReserveQueryField field, String value);

    Result<List<ResourceStatDTO>> queryResourceStats(User user);

    Result<List<ResourceStatDTO>> queryHotResources(User user, int TopN);

    Result<List<UserReserveStatDTO>> queryUserStats(User user);

    Result<Map<ReserveStatus, Long>> queryStatusSummary(User user);
}
