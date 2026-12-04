package common;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import common.annotation.OperationLog;
import dao.DaoFactory;
import entity.CampusResource;
import entity.OperationLogRecord;
import entity.ReserveRecord;
import entity.User;
import service.UserService;

// Synchronous logging. Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class LogAspect {
    private static boolean failureReported;

    private LogAspect() {
    }

    public static Object invoke(Object target, Method method, Object[] args, User currentUser)
            throws Throwable {
        // 使用声明参数类型定位实现方法，null 实参和重载不会改变签名。
        Method implementation = target.getClass().getMethod(method.getName(), method.getParameterTypes());
        OperationLog annotation = implementation.getAnnotation(OperationLog.class);
        if (annotation == null) {
            annotation = method.getAnnotation(OperationLog.class);
        }
        LocalDateTime operateTime = LocalDateTime.now();
        Object result;
        try {
            result = implementation.invoke(target, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (annotation != null) {
                record(target, implementation, args, currentUser, annotation, operateTime, null, cause);
            }
            throw cause;
        }
        if (annotation != null) {
            record(target, implementation, args, currentUser, annotation, operateTime, result, null);
        }
        return result;
    }

    private static void record(Object target, Method method, Object[] args, User currentUser,
            OperationLog annotation, LocalDateTime time, Object result, Throwable error) {
        try {
            boolean authentication = isAuthentication(target, method);
            List<String> secrets = collectSecrets(args, currentUser, result, authentication);
            String username = authentication ? (String) args[0]
                    : currentUser == null ? null : currentUser.getUsername();
            if (username == null || username.trim().isEmpty()) {
                username = "未登录";
            }
            OperationLogRecord record = new OperationLogRecord(UUID.randomUUID().toString(),
                    redact(username, secrets), time,
                    target.getClass().getName() + "." + method.getName(), annotation.value(),
                    redact(formatParams(args, authentication), secrets),
                    error == null ? redact(formatValue(result), secrets) : "未返回（抛出异常）",
                    error == null ? "" : redact(stackTrace(error), secrets));
            DaoFactory.getOperationLogDao().append(record);
        } catch (RuntimeException e) {
            // 日志格式化/持久化失败不得触发业务重试，也不得覆盖返回值或原异常。
            if (!failureReported) {
                System.err.println("操作日志记录失败，业务执行结果不受影响；请管理员检查 operation_log.txt。");
                failureReported = true;
            }
        }
    }

    private static boolean isAuthentication(Object target, Method method) {
        Class<?>[] types = method.getParameterTypes();
        return target instanceof UserService
                && ("login".equals(method.getName()) || "register".equals(method.getName()))
                && types.length == 2 && types[0] == String.class && types[1] == String.class;
    }

    private static List<String> collectSecrets(Object[] args, User currentUser,
            Object result, boolean authentication) {
        List<String> secrets = new ArrayList<String>();
        if (authentication && args != null && args.length > 1) {
            addSecret(secrets, (String) args[1]);
        }
        if (currentUser != null) {
            addSecret(secrets, currentUser.getPassword());
        }
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof User) {
                    addSecret(secrets, ((User) arg).getPassword());
                }
            }
        }
        Object data = result instanceof Result<?> ? ((Result<?>) result).getData() : result;
        if (data instanceof User) {
            addSecret(secrets, ((User) data).getPassword());
        }
        secrets.sort(Comparator.comparingInt(String::length).reversed());
        return secrets;
    }

    private static void addSecret(List<String> secrets, String secret) {
        if (secret != null && !secret.isEmpty()) {
            secrets.add(secret);
        }
    }

    private static String redact(String text, List<String> secrets) {
        for (String secret : secrets) {
            text = text.replace(secret, "***");
        }
        return text;
    }

    private static String formatParams(Object[] args, boolean authentication) {
        StringBuilder text = new StringBuilder("[");
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if (i > 0) {
                    text.append(", ");
                }
                text.append(authentication && i == 1 ? "password=***" : formatValue(args[i]));
            }
        }
        return text.append(']').toString();
    }

    // 只格式化当前核心业务使用的类型，不遍历 getter，不调用未知对象的 toString。
    private static String formatValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Result<?>) {
            Result<?> result = (Result<?>) value;
            return "Result{success=" + result.isSuccess() + ", msg='" + result.getMsg()
                    + "', data=" + formatValue(result.getData()) + '}';
        }
        if (value instanceof User) {
            User user = (User) value;
            return "User{username='" + user.getUsername() + "', password=***, role="
                    + user.getRole() + ", registerTime=" + user.getRegisterTime() + '}';
        }
        if (value instanceof String || value instanceof Number || value instanceof Boolean
                || value instanceof Enum<?> || value instanceof LocalDateTime
                || value instanceof CampusResource || value instanceof ReserveRecord) {
            return String.valueOf(value);
        }
        return "<" + value.getClass().getName() + ">";
    }

    private static String stackTrace(Throwable error) {
        StringWriter text = new StringWriter();
        try (PrintWriter writer = new PrintWriter(text)) {
            error.printStackTrace(writer);
        }
        return text.toString();
    }
}
