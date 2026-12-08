import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import common.Result;
import common.util.ThreadPoolUtil;
import controller.OperationLogController;
import controller.UserController;
import dao.DaoFactory;
import dao.OperationLogDao;
import entity.OperationLogRecord;
import entity.User;
import enums.UserRole;

// Standalone integration checks; compiled and run with Temurin JDK 8 (1.8.0_504).
public final class Task18PatternCheck {
    private static final String PASSWORD = "V51-secret-credential";
    public static void main(String[] args) throws Exception {
        switch (args[0]) {
            case "adapter": adapter(); break;
            case "decorator": decorator(); break;
            case "decorator-failure": decoratorFailure(); break;
            case "production": production(); break;
            case "production-failure": productionFailure(); break;
            case "concurrency": concurrency(); break;
            case "restart": restart(Integer.parseInt(args[1]), Integer.parseInt(args[2])); break;
            default: throw new AssertionError("Unknown scenario " + args[0]);
        }
        System.out.println("PASS " + args[0]);
    }

    private static Runnable adapter(Supplier<OperationLogDao> dao, OperationLogRecord record)
            throws Exception {
        Class<?> type;
        try {
            type = Class.forName("common.OperationLogAppendAdapter");
        } catch (ClassNotFoundException e) {
            throw new AssertionError("Missing V5.1 adapter in production classes", e);
        }
        check(Runnable.class.isAssignableFrom(type), "adapter must satisfy Runnable");
        Constructor<?> constructor = type.getConstructor(Supplier.class, OperationLogRecord.class);
        return (Runnable) constructor.newInstance(dao, record);
    }

    private static Runnable decorate(Runnable task) throws Exception {
        Class<?> type;
        try {
            type = Class.forName("common.FailureReportingLogTask");
        } catch (ClassNotFoundException e) {
            throw new AssertionError("Missing V5.1 decorator in production classes", e);
        }
        check(Runnable.class.isAssignableFrom(type), "decorator must satisfy Runnable");
        return (Runnable) type.getConstructor(Runnable.class).newInstance(task);
    }

    private static OperationLogRecord record(String id) {
        return new OperationLogRecord(id, "student", LocalDateTime.of(2026, 12, 7, 10, 0),
                "service.impl.UserServiceImpl.register", "注册", "[student, password=***]",
                "成功", "");
    }

    private static void adapter() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        OperationLogRecord record = record("adapter-one");
        Runnable task = adapter(() -> {
            lookups.incrementAndGet();
            return DaoFactory.getOperationLogDao();
        }, record);
        check(lookups.get() == 0, "DAO lookup must stay on the logging thread");
        task.run();
        check(lookups.get() == 1, "adapter must resolve DAO once per run");
        List<OperationLogRecord> logs = DaoFactory.getOperationLogDao().findAll();
        check(logs.size() == 1 && logs.get(0) == record, "adapter did not delegate one append");
        List<String> lines = Files.readAllLines(Paths.get("operation_log.txt"), StandardCharsets.UTF_8);
        check(lines.size() == 1 && lines.get(0).split("\\|", -1).length == 8,
                "adapter did not persist the existing eight-field log");
    }

    private static void decorator() throws Exception {
        decorate(() -> { });
        OperationLogRecord record = record("decorator-one");
        Runnable task = decorate(adapter(DaoFactory::getOperationLogDao, record));
        task.run();
        check(DaoFactory.getOperationLogDao().findAll().get(0) == record,
                "decorator did not delegate the successful task unchanged");
    }

    private static void decoratorFailure() throws Exception {
        Files.createDirectory(Paths.get("operation_log.txt"));
        Runnable task = decorate(adapter(DaoFactory::getOperationLogDao, record("unwritable")));
        task.run();
        task.run();
        check(Files.isDirectory(Paths.get("operation_log.txt")),
                "decorator changed the failed log destination");
    }

    private static void production() throws Exception {
        UserController users = new UserController();
        Result<User> registered = users.register("alice", PASSWORD);
        check(registered.isSuccess() && registered.getData() != null, "registration failed");
        Result<User> duplicate = users.register("alice", PASSWORD);
        check(!duplicate.isSuccess() && duplicate.getData() == null, "duplicate result contract changed");
        check(ThreadPoolUtil.awaitIdle(), "logging queue did not drain");
        OperationLogController logs = new OperationLogController();
        User student = registered.getData();
        User admin = new User("admin", "admin123", UserRole.ADMIN, LocalDateTime.now());
        Result<List<OperationLogRecord>> denied = logs.queryAllLogs(student);
        check(!denied.isSuccess() && denied.getData() == null
                && "权限不足，仅管理员可以查询操作日志。".equals(denied.getMsg()),
                "student gained log access");
        Result<List<OperationLogRecord>> allowed = logs.queryLogsByUsername(admin, "alice");
        check(allowed.isSuccess() && allowed.getData().size() == 2,
                "administrator did not see success and exception logs");
        for (OperationLogRecord item : allowed.getData()) {
            check("service.impl.UserServiceImpl.register".equals(item.getMethodFullName()),
                    "production chain changed log method identity");
            check(!item.getParams().contains(PASSWORD) && !item.getResultInfo().contains(PASSWORD)
                    && !item.getExceptionMsg().contains(PASSWORD), "password leaked into log record");
        }
        String disk = new String(Files.readAllBytes(Paths.get("operation_log.txt")), StandardCharsets.UTF_8);
        check(!disk.contains(PASSWORD) && disk.split("\\R").length == 2,
                "production log file changed or leaked password");
        ThreadPoolUtil.shutdown();
    }

    private static void productionFailure() throws Exception {
        Files.createDirectory(Paths.get("operation_log.txt"));
        Result<User> registered = new UserController().register("alice", PASSWORD);
        check(registered.isSuccess(), "log failure changed business success");
        check(ThreadPoolUtil.awaitIdle(), "failed log task did not complete");
        OperationLogController logs = new OperationLogController();
        Result<List<OperationLogRecord>> denied = logs.queryAllLogs(registered.getData());
        check(!denied.isSuccess() && "权限不足，仅管理员可以查询操作日志。".equals(denied.getMsg()),
                "permission check must precede log storage access");
        User admin = new User("admin", "admin123", UserRole.ADMIN, LocalDateTime.now());
        Result<List<OperationLogRecord>> unavailable = logs.queryAllLogs(admin);
        check(!unavailable.isSuccess() && unavailable.getMsg().contains("操作日志加载失败"),
                "log storage failure was hidden from administrator");
        check(Files.readAllLines(Paths.get("user.txt"), StandardCharsets.UTF_8).size() == 1,
                "log failure rolled back registration");
        ThreadPoolUtil.shutdown();
    }

    private static void concurrency() throws Exception {
        final int count = 20;
        CountDownLatch start = new CountDownLatch(1);
        Thread[] threads = new Thread[count];
        AtomicInteger success = new AtomicInteger();
        UserController users = new UserController();
        for (int i = 0; i < count; i++) {
            final String username = "student" + i;
            threads[i] = new Thread(() -> {
                try {
                    start.await();
                    if (users.register(username, PASSWORD).isSuccess()) success.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            threads[i].start();
        }
        start.countDown();
        for (Thread thread : threads) thread.join();
        check(success.get() == count, "concurrent registration lost a result");
        check(ThreadPoolUtil.awaitIdle(), "concurrent logging queue did not drain");
        check(DaoFactory.getOperationLogDao().findAll().size() == count,
                "concurrent logging lost an accepted record");
        check(Files.readAllLines(Paths.get("user.txt"), StandardCharsets.UTF_8).size() == count,
                "concurrent user data did not persist");
        check(Files.readAllLines(Paths.get("operation_log.txt"), StandardCharsets.UTF_8).size() == count,
                "concurrent log file count differs from memory");
        ThreadPoolUtil.shutdown();
    }

    private static void restart(int users, int logs) throws Exception {
        check(Files.readAllLines(Paths.get("user.txt"), StandardCharsets.UTF_8).size() == users,
                "user file changed across restart");
        check(DaoFactory.getOperationLogDao().findAll().size() == logs,
                "log DAO did not reload persisted records");
        check(new UserController().login(users == 1 ? "alice" : "student0", PASSWORD).isSuccess(),
                "persisted user cannot log in after restart");
        ThreadPoolUtil.shutdown();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
