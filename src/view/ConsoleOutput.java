package view;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import common.Result;
import entity.User;
// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class ConsoleOutput {
    private static final Map<Class<?>, Function<Object, String>> FORMATTERS = formatters();
    private ConsoleOutput() {
    }
    public static void showResult(Result<?> result) {
        System.out.println(result.getMsg());
        if (result.isSuccess() && result.getData() != null) {
            if (result.getData() instanceof List<?>) {
                for (Object item : (List<?>) result.getData()) {
                    System.out.println(format(item));
                }
            } else {
                System.out.println(format(result.getData()));
            }
        }
    }
    public static void showFailure(String message) { showResult(Result.fail(message)); }
    public static void showUnexpectedFailure(Throwable error) {
        showFailure("系统操作失败，请稍后重试。");
        // 诊断仅输出异常类型和调用位置，避免异常消息包含输入数据。
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            System.err.println(cause.getClass().getName());
            for (StackTraceElement frame : cause.getStackTrace()) {
                System.err.println("\tat " + frame);
            }
        }
    }
    private static String format(Object value) {
        Function<Object, String> formatter = FORMATTERS.get(value.getClass());
        return formatter == null ? String.valueOf(value) : formatter.apply(value);
    }
    private static Map<Class<?>, Function<Object, String>> formatters() {
        Map<Class<?>, Function<Object, String>> formatters =
                new HashMap<Class<?>, Function<Object, String>>();
        formatters.put(User.class, value -> {
            User user = (User) value;
            return "User{username='" + user.getUsername() + '\''
                    + ", role='" + (user.getRole() == null ? null : user.getRole().getCode()) + '\''
                    + ", registerTime=" + user.getRegisterTime() + '}';
        });
        return formatters;
    }
}
