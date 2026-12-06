package common.util;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// Target runtime: Temurin JDK 8 (1.8.0_504).
public final class ThreadPoolUtil {
    private static final AtomicInteger THREAD_NUMBER = new AtomicInteger();
    private static final Object PENDING_LOCK = new Object();
    private static int pending;

    private ThreadPoolUtil() {
    }

    private static final class Holder {
        private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(
                2, 4, 60L, TimeUnit.SECONDS, new ArrayBlockingQueue<Runnable>(128),
                new ThreadFactory() {
                    @Override
                    public Thread newThread(Runnable task) {
                        Thread thread = new Thread(task, "operation-log-" + THREAD_NUMBER.incrementAndGet());
                        thread.setDaemon(true);
                        return thread;
                    }
                }, new ThreadPoolExecutor.AbortPolicy());
    }

    public static boolean submit(Runnable task) {
        synchronized (PENDING_LOCK) {
            pending++;
        }
        try {
            Holder.POOL.execute(() -> {
                try {
                    task.run();
                } finally {
                    taskFinished();
                }
            });
            return true;
        } catch (RejectedExecutionException e) {
            taskFinished();
            return false;
        }
    }

    public static boolean awaitIdle() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        synchronized (PENDING_LOCK) {
            while (pending != 0) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    return false;
                }
                try {
                    TimeUnit.NANOSECONDS.timedWait(PENDING_LOCK, remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return true;
    }

    private static void taskFinished() {
        synchronized (PENDING_LOCK) {
            pending--;
            PENDING_LOCK.notifyAll();
        }
    }

    public static void shutdown() {
        ThreadPoolExecutor pool = Holder.POOL;
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                System.err.println("操作日志线程池等待超时，仍有未完成的日志任务。");
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            System.err.println("操作日志线程池等待被中断，仍有未完成的日志任务。");
        }
    }
}
