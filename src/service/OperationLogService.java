package service;

import common.Result;
import entity.OperationLogRecord;
import entity.User;

import java.util.List;

/**
 * 操作日志业务接口，提供管理员查询日志和日志权限校验。
 * <p>
 * 当前源码以 Temurin JDK 8（1.8.0_504）为目标运行环境。
 */
public interface OperationLogService {
    /**
     * 校验用户是否具有操作日志查询权限。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    void requireAdminAccess(User user);

    /**
     * 查询全部操作日志，结果按操作时间降序排列。
     * <p>
     * 查询前会等待异步日志写入完成；等待超时则返回失败结果。
     *
     * @param user 当前管理员
     * @return 按操作时间降序排列的日志列表；没有记录时返回空列表和对应提示
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.DataAccessException 日志存储不可用时抛出
     */
    Result<List<OperationLogRecord>> queryAllLogs(User user);

    /**
     * 按用户名精确查询操作日志，结果按操作时间降序排列。
     * <p>
     * 查询前会等待异步日志写入完成；等待超时则返回失败结果。
     *
     * @param user 当前管理员
     * @param username 待查询用户名，不能为空白
     * @return 指定用户的日志列表；没有匹配时返回空列表和对应提示
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ParameterEmptyException 用户名为空白时抛出
     * @throws common.exception.DataAccessException 日志存储不可用时抛出
     */
    Result<List<OperationLogRecord>> queryLogsByUsername(User user, String username);
}
