package service.impl;

import common.Result;
import common.exception.DataAccessException;
import common.exception.PermissionDeniedException;
import entity.User;
import enums.UserRole;
import utils.ObjectReflectUtil;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 服务实现共用的权限校验、查询结果包装和持久化失败补偿辅助方法。
 */
final class ServiceSupport {
    /**
     * 跨服务共享的业务领域锁，用于串行化涉及 DAO 读写和补偿的复合操作。
     */
    static final Object DOMAIN_LOCK = new Object();

    /**
     * 工具类禁止外部实例化。
     */
    private ServiceSupport() {
    }

    /**
     * 校验当前用户具有指定角色之一。
     *
     * @param user 当前操作用户；为 {@code null} 或全部字段为 {@code null} 时视为未登录
     * @param message 权限不足时抛出的异常提示
     * @param allowedRoles 允许访问的角色列表
     * @throws PermissionDeniedException 用户无效或角色不在允许列表中时抛出
     */
    static void requireRole(User user, String message, UserRole... allowedRoles) {
        if (ObjectReflectUtil.isAllFieldNull(user)) {
            throw new PermissionDeniedException(message);
        }
        for (UserRole role : allowedRoles) {
            if (role == user.getRole()) {
                return;
            }
        }
        throw new PermissionDeniedException(message);
    }

    /**
     * 收集查询结果并包装为成功结果。
     *
     * @param stream 查询过滤后的实体流；调用后该流会被消费
     * @param successMsg 结果非空时使用的提示
     * @param emptyMsg 结果为空时使用的提示
     * @param <T> 结果元素类型
     * @return 包含列表数据与对应提示的成功结果
     */
    static <T> Result<List<T>> collectQuery(Stream<T> stream,
                                            String successMsg, String emptyMsg) {
        List<T> matched = stream.collect(Collectors.toList());
        return Result.success(matched.isEmpty() ? emptyMsg : successMsg, matched);
    }

    /**
     * 执行持久化操作，并在出现数据访问异常时执行补偿。
     *
     * @param persist 主持久化操作
     * @param rollback 主操作失败时用于恢复内存状态的补偿操作
     * @throws DataAccessException 主操作失败且补偿成功时重新抛出原异常；
     *                             补偿也失败时抛出组合异常，并保留原异常与补偿异常
     */
    static void persistOrRollback(Runnable persist, Runnable rollback) {
        try {
            persist.run();
        } catch (DataAccessException failure) {
            try {
                rollback.run();
            } catch (DataAccessException rollbackFailure) {
                DataAccessException combined = new DataAccessException(
                        "数据保存失败且回滚失败，请联系管理员检查数据。", failure);
                combined.addSuppressed(rollbackFailure);
                throw combined;
            }
            throw failure;
        }
    }
}
