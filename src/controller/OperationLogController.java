package controller;

import common.Result;
import entity.OperationLogRecord;
import entity.User;
import service.OperationLogService;
import service.ServiceFactory;

import java.util.List;

public final class OperationLogController extends ControllerSupport {
    private final OperationLogService logService =
            ServiceFactory.getLoggedService(OperationLogService.class);

    public Result<Void> requireAdminAccess(User user) {
        return check(() -> logService.requireAdminAccess(user));
    }

    public Result<List<OperationLogRecord>> queryAllLogs(User user) {
        return execute(() -> logService.queryAllLogs(user));
    }

    public Result<List<OperationLogRecord>> queryLogsByUsername(User user, String username) {
        return execute(() -> logService.queryLogsByUsername(user, username));
    }
}
