package service.impl;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import common.DataAccessException;
import common.Result;
import common.util.ObjectReflectUtil;
import entity.User;
import enums.UserRole;
import common.PermissionDeniedException;
// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public abstract class AbstractService {
    protected static final Object DOMAIN_LOCK = new Object();
    protected void requireRole(User user, String message, UserRole... allowedRoles) {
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
    protected <T> Result<List<T>> collectQuery(Stream<T> stream,
            String successMsg, String emptyMsg) {
        List<T> matched = stream.collect(Collectors.toList());
        return Result.success(matched.isEmpty() ? emptyMsg : successMsg, matched);
    }
    protected void persistOrRollback(Runnable persist, Runnable rollback) {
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
