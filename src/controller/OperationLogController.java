package controller;

import java.util.List;

import common.Result;
import entity.OperationLogRecord;
import entity.User;
import service.OperationLogService;
import service.ServiceFactory;

// Target runtime: Temurin JDK 8 (1.8.0_504).
public final class OperationLogController extends ControllerSupport {
    private final OperationLogService logService = ServiceFactory.getOperationLogService();

    public Result<Void> requireAdminAccess(User user) {
        return check(() -> invokeVoid(logService, OperationLogService.class, "requireAdminAccess",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<List<OperationLogRecord>> queryAllLogs(User user) {
        return execute(() -> invokeResult(logService, OperationLogService.class, "queryAllLogs",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<List<OperationLogRecord>> queryLogsByUsername(User user, String username) {
        return execute(() -> invokeResult(logService, OperationLogService.class, "queryLogsByUsername",
                new Class<?>[] {User.class, String.class}, user, user, username));
    }
}
