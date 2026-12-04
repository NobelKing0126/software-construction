package service;

import java.util.List;

import common.Result;
import entity.OperationLogRecord;
import entity.User;

// Target runtime: Temurin JDK 8 (1.8.0_504).
public interface OperationLogService {
    void requireAdminAccess(User user);

    Result<List<OperationLogRecord>> queryAllLogs(User user);

    Result<List<OperationLogRecord>> queryLogsByUsername(User user, String username);
}
