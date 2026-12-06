import common.Result;
import common.util.ThreadPoolUtil;
import controller.OperationLogController;
import controller.ReserveController;
import controller.ResourceController;
import controller.UserController;
import dao.DaoFactory;
import entity.CampusResource;
import entity.OperationLogRecord;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveStatus;
import enums.ResourceStatus;
import enums.UserRole;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

// Run each scenario in a fresh JDK 8 JVM whose cwd is an isolated test directory.
public final class Task17ConcurrencyCheck {
    private static final User ADMIN = new User("admin", "admin123", UserRole.ADMIN,
            LocalDateTime.of(2026, 1, 1, 0, 0));
    private static final User STUDENT = new User("student", "student123", UserRole.STUDENT,
            LocalDateTime.of(2026, 1, 1, 0, 0));

    private Task17ConcurrencyCheck() {
    }

    public static void main(String[] args) throws Exception {
        switch (args[0]) {
            case "pool": pool(); break;
            case "async": async(); break;
            case "log-failure": logFailure(); break;
            case "append-failure": appendFailure(); break;
            case "rejected-log": rejectedLog(); break;
            case "logs": logs(); break;
            case "logs-restart": check(DaoFactory.getOperationLogDao().findAll().size() == 64,
                    "restart lost logs"); break;
            case "history": history(); break;
            case "history-restart": historyRestart(); break;
            case "booking": booking(); break;
            case "booking-restart": bookingRestart(); break;
            default: throw new AssertionError(args[0]);
        }
        System.out.println("PASS " + args[0]);
    }

    private static void pool() throws Exception {
        CountDownLatch entered = new CountDownLatch(4);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger completed = new AtomicInteger();
        Runnable blocked = () -> {
            check(Thread.currentThread().getName().startsWith("operation-log-"), "thread name");
            entered.countDown();
            await(release);
            completed.incrementAndGet();
        };
        check(ThreadPoolUtil.submit(blocked), "first worker rejected");
        check(ThreadPoolUtil.submit(blocked), "second worker rejected");
        for (int i = 0; i < 128; i++) check(ThreadPoolUtil.submit(blocked), "queue rejected");
        check(ThreadPoolUtil.submit(blocked), "third worker rejected");
        check(ThreadPoolUtil.submit(blocked), "fourth worker rejected");
        entered.await();
        check(!ThreadPoolUtil.submit(blocked), "full pool did not reject");
        Thread releaser = new Thread(release::countDown);
        releaser.start();
        ThreadPoolUtil.shutdown();
        ThreadPoolUtil.shutdown();
        check(completed.get() == 132, "shutdown lost tasks: " + completed.get());
        check(!ThreadPoolUtil.submit(() -> {}), "submit after shutdown was accepted");
        System.out.println("POOL accepted=132 rejected=1 completed=" + completed.get());
    }

    private static void async() throws Exception {
        CountDownLatch entered = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        Runnable blocker = () -> { entered.countDown(); await(release); };
        check(ThreadPoolUtil.submit(blocker), "blocker rejected");
        check(ThreadPoolUtil.submit(blocker), "blocker rejected");
        entered.await();
        Result<User> result = new UserController().register("alice", "secret123");
        check(result.isSuccess(), "register failed: " + result.getMsg());
        check(!Files.exists(Paths.get("operation_log.txt")), "log persisted before controller returned");
        release.countDown();
        check(ThreadPoolUtil.awaitIdle(), "logs did not drain");
        Result<List<OperationLogRecord>> query = new OperationLogController().queryAllLogs(ADMIN);
        check(query.isSuccess() && query.getData().size() == 1, "query did not see committed log");
        check(Files.size(Paths.get("operation_log.txt")) > 0, "empty log");
        check(!new String(Files.readAllBytes(Paths.get("operation_log.txt")), StandardCharsets.UTF_8)
                .contains("secret123"), "password leaked");
        ThreadPoolUtil.shutdown();
        System.out.println("ASYNC register=success logBeforeRelease=absent logAfterDrain=1");
    }

    private static void logs() throws Exception {
        int count = 64;
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        List<Thread> submitters = new ArrayList<Thread>();
        for (int i = 0; i < count; i++) {
            final int id = i;
            Thread thread = new Thread(() -> {
                await(start);
                OperationLogRecord record = new OperationLogRecord("log-" + id, "student",
                        LocalDateTime.of(2026, 1, 1, 0, 0), "test.concurrent", "并发写入",
                        "[" + id + "|\\\n]", "成功", "");
                if (ThreadPoolUtil.submit(() -> DaoFactory.getOperationLogDao().append(record))) {
                    accepted.incrementAndGet();
                }
            });
            submitters.add(thread);
            thread.start();
        }
        start.countDown();
        for (Thread thread : submitters) thread.join();
        check(accepted.get() == count, "log submission rejected");
        check(ThreadPoolUtil.awaitIdle(), "logs did not drain");
        check(DaoFactory.getOperationLogDao().findAll().size() == count, "in-memory log count");
        check(Files.readAllLines(Paths.get("operation_log.txt"), StandardCharsets.UTF_8).size() == count,
                "file log count");
        ThreadPoolUtil.shutdown();
        System.out.println("LOGS threads=64 accepted=64 fileLines=64");
    }

    private static void history() throws Exception {
        check(DaoFactory.getOperationLogDao().findAll().size() == 22, "V4.3 history not loaded");
        check(new UserController().register("alice", "secret123").isSuccess(), "new history append failed");
        ThreadPoolUtil.shutdown();
        historyRestart();
        System.out.println("HISTORY old=22 new=23");
    }

    private static void historyRestart() throws Exception {
        byte[] before = Files.readAllBytes(Paths.get("history-original.bin"));
        byte[] after = Files.readAllBytes(Paths.get("operation_log.txt"));
        check(after.length > before.length, "new log not appended");
        for (int i = 0; i < before.length; i++) check(before[i] == after[i], "history bytes changed");
        check(DaoFactory.getOperationLogDao().findAll().size() == 23, "history restart count");
    }

    private static void logFailure() throws Exception {
        Files.createDirectory(Paths.get("operation_log.txt"));
        Result<User> result = new UserController().register("alice", "secret123");
        check(result.isSuccess(), "log failure changed business result");
        check(ThreadPoolUtil.awaitIdle(), "failed log did not finish");
        Result<List<OperationLogRecord>> query = new OperationLogController().queryAllLogs(ADMIN);
        check(!query.isSuccess() && query.getMsg().contains("暂不可用"), "log failure not explicit");
        check(Files.isDirectory(Paths.get("operation_log.txt")), "failed log changed path");
        ThreadPoolUtil.shutdown();
        System.out.println("LOG_FAILURE business=success query=unavailable");
    }

    private static void appendFailure() throws Exception {
        check(DaoFactory.getOperationLogDao().findAll().isEmpty(), "initial log count");
        Files.move(Paths.get("operation_log.txt"), Paths.get("operation_log.backup"));
        Files.createDirectory(Paths.get("operation_log.txt"));
        Result<User> result = new UserController().register("alice", "secret123");
        check(result.isSuccess(), "append failure changed business result");
        check(ThreadPoolUtil.awaitIdle(), "failed append did not finish");
        check(!new OperationLogController().queryAllLogs(ADMIN).isSuccess(),
                "append failure did not mark logs unavailable");
        check(Files.size(Paths.get("operation_log.backup")) == 0, "old log changed");
        ThreadPoolUtil.shutdown();
        System.out.println("APPEND_FAILURE business=success query=unavailable oldBytes=0");
    }

    private static void rejectedLog() throws Exception {
        CountDownLatch entered = new CountDownLatch(4);
        CountDownLatch release = new CountDownLatch(1);
        Runnable blocked = () -> { entered.countDown(); await(release); };
        check(ThreadPoolUtil.submit(blocked), "worker rejected");
        check(ThreadPoolUtil.submit(blocked), "worker rejected");
        for (int i = 0; i < 128; i++) check(ThreadPoolUtil.submit(() -> {}), "queue rejected");
        check(ThreadPoolUtil.submit(blocked), "worker rejected");
        check(ThreadPoolUtil.submit(blocked), "worker rejected");
        entered.await();
        Result<User> result = new UserController().register("alice", "secret123");
        check(result.isSuccess(), "rejection changed business result");
        release.countDown();
        check(ThreadPoolUtil.awaitIdle(), "pool did not drain");
        check(DaoFactory.getOperationLogDao().findAll().isEmpty(), "rejected log appeared");
        ThreadPoolUtil.shutdown();
        System.out.println("REJECTED_LOG business=success persisted=0");
    }

    private static void booking() throws Exception {
        Files.write(Paths.get("user.txt"),
                "admin|admin123|admin|2026-01-01T00:00\nstudent|student123|student|2026-01-01T00:00\n"
                        .getBytes(StandardCharsets.UTF_8));
        Files.write(Paths.get("resource.txt"),
                "r1|Room|lab|AVAILABLE|A|room\nr2|Room2|lab|AVAILABLE|A|room\n"
                        .getBytes(StandardCharsets.UTF_8));
        Files.write(Paths.get("reserve.txt"), new byte[0]);
        ReserveController reserve = new ReserveController();
        ResourceController resource = new ResourceController();
        LocalDateTime startTime = LocalDateTime.of(2027, 1, 1, 10, 0);
        LocalDateTime endTime = startTime.plusHours(1);
        int n = 12;
        AtomicInteger submitted = parallel(n, () -> reserve.submitReserve(STUDENT, "r1", startTime,
                endTime, "test").isSuccess());
        check(submitted.get() == n, "V4.3 pending semantics changed");
        List<ReserveRecord> records = DaoFactory.getReserveRecordDao().findAll();
        check(records.size() == n, "submit count");
        String id = records.get(0).getRecordId();
        AtomicInteger approved = parallel(n, () -> {
            Result<ReserveRecord> outcome = reserve.auditReserve(ADMIN, id, AuditDecision.APPROVE, "");
            if (!outcome.isSuccess()) check(outcome.getMsg().contains("已处理"), "audit failure message");
            return outcome.isSuccess();
        });
        check(approved.get() == 1, "duplicate approval: " + approved.get());
        check(DaoFactory.getResourceDao().findById("r1").getStatus() == ResourceStatus.OCCUPIED,
                "resource not occupied");
        AtomicInteger cancelled = parallel(n, () -> reserve.cancelReserve(STUDENT, id).isSuccess());
        check(cancelled.get() == 1, "duplicate cancel: " + cancelled.get());
        check(DaoFactory.getResourceDao().findById("r1").getStatus() == ResourceStatus.AVAILABLE,
                "resource not released");
        AtomicInteger order = new AtomicInteger();
        AtomicInteger races = parallel(n, () -> {
            if (order.getAndIncrement() == 0) {
                return resource.deleteResource(ADMIN, "r2").isSuccess();
            }
            return reserve.submitReserve(STUDENT, "r2", startTime, endTime, "race").isSuccess();
        });
        CampusResource r2 = DaoFactory.getResourceDao().findById("r2");
        check(r2 != null || DaoFactory.getReserveRecordDao().findAll().stream().noneMatch(record ->
                record.getResourceId().equals("r2") && record.getStatus() == ReserveStatus.PENDING),
                "pending booking resource deleted");
        check(DaoFactory.getReserveRecordDao().findAll().stream().filter(record ->
                record.getStatus() == ReserveStatus.PASS).count() == 0, "dangling PASS");
        check(Files.readAllLines(Paths.get("reserve.txt"), StandardCharsets.UTF_8).size()
                == DaoFactory.getReserveRecordDao().findAll().size(), "reserve file differs from memory");
        check(Files.readAllLines(Paths.get("resource.txt"), StandardCharsets.UTF_8).size()
                == DaoFactory.getResourceDao().findAll().size(), "resource file differs from memory");
        Files.write(Paths.get("expected-reserve-count.txt"),
                Integer.toString(DaoFactory.getReserveRecordDao().findAll().size())
                        .getBytes(StandardCharsets.UTF_8));
        ThreadPoolUtil.shutdown();
        System.out.println("BOOKING threads=12 pending=12 approve=1 cancel=1 raceSuccess="
                + races.get() + " r2Exists=" + (r2 != null));
    }

    private static void bookingRestart() throws Exception {
        check(DaoFactory.getResourceDao().findById("r1").getStatus() == ResourceStatus.AVAILABLE,
                "restart resource state");
        CampusResource r2 = DaoFactory.getResourceDao().findById("r2");
        check(r2 != null || DaoFactory.getReserveRecordDao().findAll().stream().noneMatch(record ->
                record.getResourceId().equals("r2") && record.getStatus() == ReserveStatus.PENDING),
                "restart dangling pending");
        int expected = Integer.parseInt(new String(Files.readAllBytes(Paths.get("expected-reserve-count.txt")),
                StandardCharsets.UTF_8));
        check(DaoFactory.getReserveRecordDao().findAll().size() == expected, "restart reserve count");
        check(DaoFactory.getReserveRecordDao().findAll().stream().filter(record ->
                record.getStatus() == ReserveStatus.CANCEL).count() == 1, "restart cancel state");
    }

    private interface Action { boolean run(); }

    private static AtomicInteger parallel(int n, Action action) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
        List<Thread> threads = new ArrayList<Thread>();
        for (int i = 0; i < n; i++) {
            Thread thread = new Thread(() -> {
                await(start);
                try {
                    if (action.run()) successes.incrementAndGet();
                } catch (Throwable error) {
                    failure.compareAndSet(null, error);
                }
            });
            threads.add(thread);
            thread.start();
        }
        start.countDown();
        for (Thread thread : threads) thread.join();
        if (failure.get() != null) throw new AssertionError(failure.get());
        return successes;
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
