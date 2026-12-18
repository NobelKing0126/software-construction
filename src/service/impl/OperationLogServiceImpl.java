package service.impl;

import common.Result;
import common.exception.ParameterEmptyException;
import dao.DaoFactory;
import dao.OperationLogDao;
import entity.OperationLogRecord;
import entity.User;
import enums.UserRole;
import service.OperationLogService;
import utils.TextUtil;
import utils.ThreadPoolUtil;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Target runtime: Temurin JDK 8 (1.8.0_504).
public final class OperationLogServiceImpl implements OperationLogService {
    private static OperationLogServiceImpl instance;
    private final OperationLogDao logs;

    private OperationLogServiceImpl() {
        logs = DaoFactory.getOperationLogDao();
    }

    public static synchronized OperationLogServiceImpl getInstance() {
        if (instance == null) instance = new OperationLogServiceImpl();
        return instance;
    }

    @Override
    public void requireAdminAccess(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以查询操作日志。", UserRole.ADMIN);
    }

    @Override
    public Result<List<OperationLogRecord>> queryAllLogs(User user) {
        requireAdminAccess(user);
        if (!ThreadPoolUtil.awaitIdle()) {
            return Result.fail("操作日志尚未写入完成，请稍后重试。");
        }
        return ServiceSupport.collectQuery(logs.findAll().stream()
                        .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed()),
                "查询全部操作日志成功。", "当前没有操作日志。");
    }

    @Override
    public Result<List<OperationLogRecord>> queryLogsByUsername(User user, String username) {
        requireAdminAccess(user);
        if (!ThreadPoolUtil.awaitIdle()) {
            return Result.fail("操作日志尚未写入完成，请稍后重试。");
        }
        String queryUsername = Optional.ofNullable(username)
                .filter(value -> !TextUtil.isBlank(value))
                .orElseThrow(() -> new ParameterEmptyException("查询用户名不能为空。"));
        return ServiceSupport.collectQuery(logs.findAll().stream()
                        .filter(record -> queryUsername.equals(record.getUsername()))
                        .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed()),
                "按用户名查询操作日志成功。", "未找到该用户的操作日志。");
    }
}
