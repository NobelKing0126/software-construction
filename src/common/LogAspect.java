package common;

import common.annotation.OperationLog;
import dao.DaoFactory;
import entity.OperationLogRecord;
import entity.User;
import utils.ObjectReflectUtil;
import utils.TextUtil;
import utils.ThreadPoolUtil;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class LogAspect {
    private static final String PASSWORD_FIELD = "password";
    private static final int USERNAME_ARG_INDEX = 0;
    private static final int PASSWORD_ARG_INDEX = 1;

    private LogAspect() {
    }

    public static Object invoke(Object target, Method method, Object[] args, User currentUser)
            throws Throwable {
        Method implementation = target.getClass().getMethod(method.getName(), method.getParameterTypes());
        OperationLog annotation = implementation.getAnnotation(OperationLog.class);
        if (annotation == null) annotation = method.getAnnotation(OperationLog.class);
        LocalDateTime operateTime = LocalDateTime.now();
        Object result;
        try {
            result = implementation.invoke(target, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (annotation != null)
                record(target, implementation, args, currentUser, annotation, operateTime, null, cause);
            throw cause;
        }
        if (annotation != null)
            record(target, implementation, args, currentUser, annotation, operateTime, result, null);
        return result;
    }

    @SuppressWarnings("unchecked")
    public static <T> T proxy(Class<T> type, T target) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    User user = args != null && args.length > USERNAME_ARG_INDEX
                            && args[USERNAME_ARG_INDEX] instanceof User
                            ? (User) args[USERNAME_ARG_INDEX] : null;
                    return invoke(target, method, args, user);
                });
    }

    private static void record(Object target, Method method, Object[] args, User currentUser,
                               OperationLog annotation, LocalDateTime time, Object result, Throwable error) {
        try {
            boolean authentication = annotation.authentication();
            List<String> secrets = collectSecrets(args, currentUser, result, authentication);
            String username = authentication ? (String) args[USERNAME_ARG_INDEX]
                    : currentUser == null ? null : currentUser.getUsername();
            if (TextUtil.isBlank(username)) username = "未登录";
            final OperationLogRecord record = new OperationLogRecord(
                    TextUtil.uniqueUuid(id -> false), redact(username, secrets), time,
                    target.getClass().getName() + "." + method.getName(), annotation.value(),
                    redact(formatParams(args, authentication), secrets),
                    error == null ? redact(formatValue(result), secrets) : "未返回（抛出异常）",
                    error == null ? "" : redact(stackTrace(error), secrets));
            if (!ThreadPoolUtil.submit(new FailureReportingLogTask(
                    new OperationLogAppendAdapter(DaoFactory::getOperationLogDao, record)))) {
                FailureReportingLogTask.reportFailure();
            }
        } catch (RuntimeException e) {
            FailureReportingLogTask.reportFailure();
        }
    }

    private static List<String> collectSecrets(Object[] args, User currentUser,
                                               Object result, boolean authentication) {
        List<String> secrets = new ArrayList<String>();
        if (authentication && args != null && args.length > PASSWORD_ARG_INDEX)
            addSecret(secrets, (String) args[PASSWORD_ARG_INDEX]);
        if (currentUser != null) addSecret(secrets, currentUser.getPassword());
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof User) addSecret(secrets, ((User) arg).getPassword());
            }
        }
        Object data = result instanceof Result<?> ? ((Result<?>) result).getData() : result;
        if (data instanceof User) addSecret(secrets, ((User) data).getPassword());
        secrets.sort(Comparator.comparingInt(String::length).reversed());
        return secrets;
    }

    private static void addSecret(List<String> secrets, String secret) {
        if (secret != null && !secret.isEmpty()) secrets.add(secret);
    }

    private static String redact(String text, List<String> secrets) {
        for (String secret : secrets) text = text.replace(secret, "***");
        return text;
    }

    private static String formatParams(Object[] args, boolean authentication) {
        StringBuilder text = new StringBuilder("[");
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if (i > 0) text.append(", ");
                text.append(authentication && i == PASSWORD_ARG_INDEX
                        ? "password=***" : formatValue(args[i]));
            }
        }
        return text.append(']').toString();
    }

    private static String formatValue(Object value) {
        return value == null ? "null"
                : ObjectReflectUtil.objectToString(value, Collections.singleton(PASSWORD_FIELD));
    }

    private static String stackTrace(Throwable error) {
        StringWriter text = new StringWriter();
        try (PrintWriter writer = new PrintWriter(text)) {
            error.printStackTrace(writer);
        }
        return text.toString();
    }
}
