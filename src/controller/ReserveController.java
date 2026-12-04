package controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import common.Result;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;
import service.ReserveRecordService;
import service.ServiceFactory;

public final class ReserveController extends ControllerSupport {
    private final ReserveRecordService reserveService = ServiceFactory.getReserveRecordService();

    public common.Result<Void> requireStudentAccess(User user) {
        return check(() -> invokeVoid(reserveService, ReserveRecordService.class, "requireStudentAccess",
                new Class<?>[] {User.class}, user, user));
    }

    public common.Result<Void> requireAdminReserveAccess(User user) {
        return check(() -> invokeVoid(reserveService, ReserveRecordService.class, "requireAdminReserveAccess",
                new Class<?>[] {User.class}, user, user));
    }

    public common.Result<ReserveRecord> submitReserve(User user, String resourceId,
                                                      LocalDateTime start, LocalDateTime end, String remark) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "submitReserve",
                new Class<?>[] {User.class, String.class, LocalDateTime.class, LocalDateTime.class,
                        String.class}, user, user, resourceId, start, end, remark));
    }

    public common.Result<List<ReserveRecord>> queryMyReserves(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryMyReserves",
                new Class<?>[] {User.class}, user, user));
    }

    public common.Result<ReserveRecord> cancelReserve(User user, String recordId) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "cancelReserve",
                new Class<?>[] {User.class, String.class}, user, user, recordId));
    }

    public Result<List<ReserveRecord>> queryAllReserves(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryAllReserves",
                new Class<?>[] {User.class}, user, user));
    }

    public common.Result<List<ReserveRecord>> queryPendingReserves(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryPendingReserves",
                new Class<?>[] {User.class}, user, user));
    }

    public common.Result<ReserveRecord> auditReserve(User user, String recordId,
                                                     AuditDecision decision, String rejectReason) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "auditReserve",
                new Class<?>[] {User.class, String.class, AuditDecision.class, String.class},
                user, user, recordId, decision, rejectReason));
    }

    public common.Result<List<ReserveRecord>> queryReserves(User user, ReserveQueryField field, String value) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryReserves",
                new Class<?>[] {User.class, ReserveQueryField.class, String.class}, user, user, field, value));
    }

    public Result<List<ResourceStatDTO>> queryResourceStats(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryResourceStats",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<List<ResourceStatDTO>> queryHotResources(User user, int topN) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryHotResources",
                new Class<?>[] {User.class, int.class}, user, user, topN));
    }

    public Result<List<UserReserveStatDTO>> queryUserStats(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryUserStats",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<Map<ReserveStatus, Long>> queryStatusSummary(User user) {
        return execute(() -> invokeResult(reserveService, ReserveRecordService.class, "queryStatusSummary",
                new Class<?>[] {User.class}, user, user));
    }

}
