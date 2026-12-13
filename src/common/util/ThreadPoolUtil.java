package common.util;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
/** Shared bounded asynchronous worker pool. Temurin JDK 8. */
public final class ThreadPoolUtil {
    private static final int CORE_SIZE = 2, MAX_SIZE = 4, QUEUE_SIZE = 128;
    private static final long KEEP_ALIVE_SECONDS = 60L, WAIT_SECONDS = 10L;
    private static final String THREAD_PREFIX = "async-worker-";
    private static final ThreadPoolUtil INSTANCE = new ThreadPoolUtil();
    private static final AtomicInteger THREAD_NUMBER = new AtomicInteger();
    private static final Object PENDING_LOCK = new Object();
    private static int pending;
    private ThreadPoolUtil() {
    }
    public static ThreadPoolUtil getInstance() {
        return INSTANCE;
    }
    private static final class Holder {
        private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(
                CORE_SIZE, MAX_SIZE, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
                new ArrayBlockingQueue<Runnable>(QUEUE_SIZE), task -> {
                    Thread thread = new Thread(task,
                            THREAD_PREFIX + THREAD_NUMBER.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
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
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        synchronized (PENDING_LOCK) {
            while (pending != 0) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) return false;
                try {
                    TimeUnit.NANOSECONDS.timedWait(PENDING_LOCK, remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
            return true;
        }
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
            if (!pool.awaitTermination(WAIT_SECONDS, TimeUnit.SECONDS)) pool.shutdownNow();
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
