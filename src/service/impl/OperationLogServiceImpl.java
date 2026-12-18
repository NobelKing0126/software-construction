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

/**
 * 操作日志业务实现，提供管理员日志查询功能。
 * <p>
 * 查询前通过 {@link ThreadPoolUtil#awaitIdle()} 等待异步日志写入任务完成；
 * 当前源码以 Temurin JDK 8（1.8.0_504）为目标运行环境。
 */
public final class OperationLogServiceImpl implements OperationLogService {
    private static OperationLogServiceImpl instance;
    private final OperationLogDao logs;

    /**
     * 初始化单例并绑定操作日志 DAO。
     */
    private OperationLogServiceImpl() {
        logs = DaoFactory.getOperationLogDao();
    }

    /**
     * 获取操作日志服务的线程安全懒加载单例。
     *
     * @return 全局共享的操作日志服务实例
     */
    public static synchronized OperationLogServiceImpl getInstance() {
        if (instance == null) instance = new OperationLogServiceImpl();
        return instance;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void requireAdminAccess(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以查询操作日志。", UserRole.ADMIN);
    }

    /**
     * 等待异步日志写入完成后，按操作时间降序查询全部日志。
     *
     * @param user 当前管理员
     * @return 日志列表结果；等待超时时返回失败结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.DataAccessException 日志存储不可用时抛出
     */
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

    /**
     * 等待异步日志写入完成后，按用户名精确查询日志并按操作时间降序排列。
     *
     * @param user 当前管理员
     * @param username 待查询用户名，不能为空白
     * @return 指定用户的日志列表结果；等待超时时返回失败结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws ParameterEmptyException 用户名为空白时抛出
     * @throws common.exception.DataAccessException 日志存储不可用时抛出
     */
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
