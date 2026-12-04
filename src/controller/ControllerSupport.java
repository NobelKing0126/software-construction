package controller;

import java.util.function.Supplier;
import java.lang.reflect.Method;

import common.BusinessException;
import common.DataAccessException;
import common.Result;
import common.LogAspect;
import entity.User;

abstract class ControllerSupport {
    @SuppressWarnings("unchecked")
    protected <T> Result<T> invokeResult(Object target, Class<?> serviceType, String methodName,
            Class<?>[] parameterTypes, User currentUser, Object... args) {
        return (Result<T>) invokeService(target, serviceType, methodName, parameterTypes, currentUser, args);
    }

    protected void invokeVoid(Object target, Class<?> serviceType, String methodName,
            Class<?>[] parameterTypes, User currentUser, Object... args) {
        invokeService(target, serviceType, methodName, parameterTypes, currentUser, args);
    }

    private Object invokeService(Object target, Class<?> serviceType, String methodName,
            Class<?>[] parameterTypes, User currentUser, Object[] args) {
        try {
            Method method = serviceType.getMethod(methodName, parameterTypes);
            return LogAspect.invoke(target, method, args, currentUser);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            // 现有 Service 不声明受检异常；签名配置错误交给原 UI 兜底诊断。
            throw new IllegalStateException("服务方法调用失败。", e);
        }
    }

    protected <T> Result<T> execute(Supplier<Result<T>> action) {
        try {
            return action.get();
        } catch (BusinessException | DataAccessException e) {
            return common.Result.fail(e.getMessage());
        }
    }

    protected common.Result<Void> check(Runnable action) {
        return execute(() -> {
            action.run();
            return Result.<Void>success("校验通过。");
        });
    }
}
