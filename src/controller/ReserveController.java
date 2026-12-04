package controller;

import java.time.LocalDateTime;
import java.util.List;

import common.Result;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;
import service.ReserveRecordService;
import service.ServiceFactory;

public final class ReserveController extends ControllerSupport {
    private final ReserveRecordService reserveService = ServiceFactory.getReserveRecordService();

    public common.Result<Void> requireStudentAccess(User user) {
        return check(() -> reserveService.requireStudentAccess(user));
    }

    public common.Result<Void> requireAdminReserveAccess(User user) {
        return check(() -> reserveService.requireAdminReserveAccess(user));
    }

    public common.Result<ReserveRecord> submitReserve(User user, String resourceId,
                                                      LocalDateTime start, LocalDateTime end, String remark) {
        return execute(() -> reserveService.submitReserve(user, resourceId, start, end, remark));
    }

    public common.Result<List<ReserveRecord>> queryMyReserves(User user) {
        return execute(() -> reserveService.queryMyReserves(user));
    }

    public common.Result<ReserveRecord> cancelReserve(User user, String recordId) {
        return execute(() -> reserveService.cancelReserve(user, recordId));
    }

    public Result<List<ReserveRecord>> queryAllReserves(User user) {
        return execute(() -> reserveService.queryAllReserves(user));
    }

    public common.Result<List<ReserveRecord>> queryPendingReserves(User user) {
        return execute(() -> reserveService.queryPendingReserves(user));
    }

    public common.Result<ReserveRecord> auditReserve(User user, String recordId,
                                                     AuditDecision decision, String rejectReason) {
        return execute(() -> reserveService.auditReserve(user, recordId, decision, rejectReason));
    }

    public common.Result<List<ReserveRecord>> queryReserves(User user, ReserveQueryField field, String value) {
        return execute(() -> reserveService.queryReserves(user, field, value));
    }
}
