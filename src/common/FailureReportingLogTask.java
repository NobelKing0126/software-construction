package common;

import java.util.concurrent.atomic.AtomicBoolean;

// 为日志Runnable附加一次性故障诊断，不改变成功任务的执行次数；Temurin JDK 8。
public final class FailureReportingLogTask implements Runnable {
    private static final AtomicBoolean FAILURE_REPORTED = new AtomicBoolean();
    private final Runnable delegate;

    public FailureReportingLogTask(Runnable delegate) {
        this.delegate = delegate;
    }

    @Override
    public void run() {
        try {
            delegate.run();
        } catch (RuntimeException e) {
            reportFailure();
        }
    }

    static void reportFailure() {
        if (FAILURE_REPORTED.compareAndSet(false, true)) {
            System.err.println("操作日志记录失败，业务执行结果不受影响；请管理员检查 operation_log.txt。");
        }
    }
}
