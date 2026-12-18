package controller;

import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import entity.UserReserveStatDTO;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;
import service.ReserveRecordService;
import service.ServiceFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class ReserveController extends ControllerSupport {
    private final ReserveRecordService reserveService =
            ServiceFactory.getLoggedService(ReserveRecordService.class);

    public Result<Void> requireStudentAccess(User user) {
        return check(() -> reserveService.requireStudentAccess(user));
    }

    public Result<Void> requireAdminReserveAccess(User user) {
        return check(() -> reserveService.requireAdminReserveAccess(user));
    }

    public Result<ReserveRecord> submitReserve(User user, String resourceId,
                                               LocalDateTime start, LocalDateTime end, String remark) {
        return execute(() -> reserveService.submitReserve(user, resourceId, start, end, remark));
    }

    public Result<List<ReserveRecord>> queryMyReserves(User user) {
        return execute(() -> reserveService.queryMyReserves(user));
    }

    public Result<ReserveRecord> cancelReserve(User user, String recordId) {
        return execute(() -> reserveService.cancelReserve(user, recordId));
    }

    public Result<List<ReserveRecord>> queryAllReserves(User user) {
        return execute(() -> reserveService.queryAllReserves(user));
    }

    public Result<List<ReserveRecord>> queryPendingReserves(User user) {
        return execute(() -> reserveService.queryPendingReserves(user));
    }

    public Result<ReserveRecord> auditReserve(User user, String recordId,
                                              AuditDecision decision, String rejectReason) {
        return execute(() -> reserveService.auditReserve(user, recordId, decision, rejectReason));
    }

    public Result<List<ReserveRecord>> queryReserves(User user,
                                                     ReserveQueryField field, String value) {
        return execute(() -> reserveService.queryReserves(user, field, value));
    }

    public Result<List<ResourceStatDTO>> queryResourceStats(User user) {
        return execute(() -> reserveService.queryResourceStats(user));
    }

    public Result<List<ResourceStatDTO>> queryHotResources(User user, int topN) {
        return execute(() -> reserveService.queryHotResources(user, topN));
    }

    public Result<List<UserReserveStatDTO>> queryUserStats(User user) {
        return execute(() -> reserveService.queryUserStats(user));
    }

    public Result<Map<ReserveStatus, Long>> queryStatusSummary(User user) {
        return execute(() -> reserveService.queryStatusSummary(user));
    }
}
