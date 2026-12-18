package view;

import common.Result;

import java.util.List;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class ConsoleOutput {
    private ConsoleOutput() {
    }

    public static void showResult(Result<?> result) {
        System.out.println(result.getMsg());
        if (result.isSuccess() && result.getData() != null) {
            if (result.getData() instanceof List<?>) {
                for (Object item : (List<?>) result.getData()) {
                    System.out.println(item);
                }
            } else {
                System.out.println(result.getData());
            }
        }
    }

    public static void showFailure(String message) {
        showResult(Result.fail(message));
    }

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
}
