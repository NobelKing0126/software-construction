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

final class ServiceSupport {
    static final Object DOMAIN_LOCK = new Object();

    private ServiceSupport() {
    }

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

    static <T> Result<List<T>> collectQuery(Stream<T> stream,
                                            String successMsg, String emptyMsg) {
        List<T> matched = stream.collect(Collectors.toList());
        return Result.success(matched.isEmpty() ? emptyMsg : successMsg, matched);
    }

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
