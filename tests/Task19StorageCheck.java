import common.exception.DataAccessException;
import dao.DaoFactory;
import dao.OperationLogDao;
import dao.file.FileOperationLogDao;
import dao.file.FileReserveRecordDao;
import dao.file.FileResourceDao;
import dao.file.FileUserDao;
import entity.CampusResource;
import entity.OperationLogRecord;
import entity.ReserveRecord;
import entity.User;
import enums.ReserveStatus;
import enums.ResourceStatus;
import enums.UserRole;
import java.time.LocalDateTime;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Arrays;
import java.util.Properties;
import java.util.logging.Logger;

// Run each case in a fresh JVM with its own working directory. Temurin JDK 8.
public final class Task19StorageCheck {
    private Task19StorageCheck() {
    }

    public static void main(String[] args) throws Exception {
        String scenario = args[0];
        if ("db-restart".equals(scenario)) {
            check(DaoFactory.getUserDao().findByUsername("mysql-user") != null, "数据库用户未重启加载");
            check(DaoFactory.getResourceDao().findAll().size() == 1, "数据库资源重启数量不一致");
            check(DaoFactory.getReserveRecordDao().findAll().size() == 1, "数据库预约重启数量不一致");
            check(DaoFactory.getOperationLogDao().findAll().size() == 1, "数据库日志重启数量不一致");
            check(DaoFactory.getReserveRecordDao().findById("mysql-record").getStatus() == ReserveStatus.PASS,
                    "数据库预约状态未重启加载");
            System.out.println("PASS db-restart");
            return;
        }
        if ("file".equals(scenario) || "missing-config".equals(scenario)
                || "invalid-config".equals(scenario) || "empty-files".equals(scenario)) {
            checkFileFactory();
        } else if ("corrupt-user".equals(scenario)) {
            byte[] original = Files.readAllBytes(Paths.get("user.txt"));
            expectDataFailure(() -> DaoFactory.getUserDao());
            check(Arrays.equals(original, Files.readAllBytes(Paths.get("user.txt"))),
                    "损坏的用户文件被覆盖");
        } else if ("corrupt-reserve".equals(scenario)) {
            byte[] original = Files.readAllBytes(Paths.get("reserve.txt"));
            expectDataFailure(() -> DaoFactory.getReserveRecordDao());
            check(Arrays.equals(original, Files.readAllBytes(Paths.get("reserve.txt"))),
                    "损坏的预约文件被覆盖");
        } else if ("corrupt-log".equals(scenario)) {
            byte[] original = Files.readAllBytes(Paths.get("operation_log.txt"));
            expectDataFailure(() -> DaoFactory.getOperationLogDao().findAll());
            check(Arrays.equals(original, Files.readAllBytes(Paths.get("operation_log.txt"))),
                    "损坏的日志文件被覆盖");
        } else if ("db-log-error".equals(scenario)) {
            OperationLogDao logs = DaoFactory.getOperationLogDao();
            expectDataFailure(() -> logs.findAll());
            check(!Files.exists(Paths.get("operation_log.txt")), "数据库日志故障时切换到了文件日志");
        } else if ("db-real".equals(scenario)) {
            checkRealDatabase();
        } else if ("db-missing-config".equals(scenario)
                || "db-missing-driver".equals(scenario)
                || "db-connection-error".equals(scenario)
                || "db-sql-error".equals(scenario)) {
            expectDataFailure(() -> DaoFactory.getUserDao());
            expectDataFailure(() -> DaoFactory.getResourceDao());
            expectDataFailure(() -> DaoFactory.getReserveRecordDao());
            expectDataFailure(() -> DaoFactory.getOperationLogDao().findAll());
            check(!Files.exists(Paths.get("user.txt")) && !Files.exists(Paths.get("resource.txt"))
                    && !Files.exists(Paths.get("reserve.txt"))
                    && !Files.exists(Paths.get("operation_log.txt")), "数据库故障时切换到了文件数据");
        } else {
            throw new IllegalArgumentException("未知测试场景：" + scenario);
        }
        System.out.println("PASS " + scenario);
    }

    private static void checkFileFactory() {
        check(DaoFactory.getUserDao() instanceof FileUserDao, "用户 DAO 未选择文件存储");
        check(DaoFactory.getResourceDao() instanceof FileResourceDao, "资源 DAO 未选择文件存储");
        check(DaoFactory.getReserveRecordDao() instanceof FileReserveRecordDao,
                "预约 DAO 未选择文件存储");
        check(DaoFactory.getOperationLogDao() instanceof FileOperationLogDao,
                "日志 DAO 未选择文件存储");
        check(DaoFactory.getUserDao() == DaoFactory.getUserDao(), "用户 DAO 不是单例");
        check(DaoFactory.getResourceDao() == DaoFactory.getResourceDao(), "资源 DAO 不是单例");
        check(DaoFactory.getReserveRecordDao() == DaoFactory.getReserveRecordDao(), "预约 DAO 不是单例");
        check(DaoFactory.getOperationLogDao() == DaoFactory.getOperationLogDao(), "日志 DAO 不是单例");
        check(Files.exists(Paths.get("user.txt")) && Files.exists(Paths.get("resource.txt"))
                && Files.exists(Paths.get("reserve.txt"))
                && Files.exists(Paths.get("operation_log.txt")), "缺失文件未安全创建");
    }

    private static void checkRealDatabase() throws java.io.IOException {
        check(DaoFactory.getUserDao() == DaoFactory.getUserDao(), "用户 DB DAO 不是单例");
        check(DaoFactory.getResourceDao() == DaoFactory.getResourceDao(), "资源 DB DAO 不是单例");
        check(DaoFactory.getReserveRecordDao() == DaoFactory.getReserveRecordDao(), "预约 DB DAO 不是单例");
        check(DaoFactory.getOperationLogDao() == DaoFactory.getOperationLogDao(), "日志 DB DAO 不是单例");
        check(!Files.exists(Paths.get("user.txt")) && !Files.exists(Paths.get("resource.txt"))
                && !Files.exists(Paths.get("reserve.txt"))
                && !Files.exists(Paths.get("operation_log.txt")), "数据库模式创建了文件数据");

        User savedUser = new User("mysql-user", "mysql-pass", UserRole.STUDENT,
                LocalDateTime.of(2026, 12, 8, 10, 0));
        CampusResource savedResource = new CampusResource("mysql-resource", "数据库资源",
                "classroom", ResourceStatus.AVAILABLE, "D", "real database");
        LocalDateTime apply = LocalDateTime.of(2099, 1, 1, 9, 0);
        ReserveRecord savedReserve = new ReserveRecord("mysql-record", "mysql-resource",
                "mysql-user", apply, LocalDateTime.of(2099, 1, 1, 10, 0),
                LocalDateTime.of(2099, 1, 1, 11, 0), ReserveStatus.PENDING, "数据库备注");
        OperationLogRecord savedLog = new OperationLogRecord("mysql-log", "mysql-user",
                LocalDateTime.of(2026, 12, 8, 10, 1), "dao.jdbc.DBUserDao.add",
                "数据库写入", "[user=mysql-user, password=***]", "成功", "");

        DaoFactory.getUserDao().add(savedUser);
        DaoFactory.getResourceDao().add(savedResource);
        DaoFactory.getReserveRecordDao().add(savedReserve);
        DaoFactory.getUserDao().save();
        DaoFactory.getResourceDao().save();
        DaoFactory.getReserveRecordDao().save();
        DaoFactory.getOperationLogDao().append(savedLog);

        User loadedUser = DaoFactory.getUserDao().findByUsername("mysql-user");
        CampusResource loadedResource = DaoFactory.getResourceDao().findById("mysql-resource");
        ReserveRecord loadedReserve = DaoFactory.getReserveRecordDao().findById("mysql-record");
        check(loadedUser != null && "mysql-pass".equals(loadedUser.getPassword())
                && loadedUser.getRole() == UserRole.STUDENT
                && LocalDateTime.of(2026, 12, 8, 10, 0).equals(loadedUser.getRegisterTime()),
                "用户 CRUD 不完整");
        check(loadedResource != null && "数据库资源".equals(loadedResource.getName())
                && loadedResource.getStatus() == ResourceStatus.AVAILABLE,
                "资源 CRUD 不完整");
        check(loadedReserve != null && loadedReserve.getStatus() == ReserveStatus.PENDING
                && "数据库备注".equals(loadedReserve.getRemark())
                && !DaoFactory.getReserveRecordDao().existsPassedByResourceId("mysql-resource"),
                "预约 CRUD 不完整");
        check(DaoFactory.getOperationLogDao().findAll().size() == 1
                && DaoFactory.getOperationLogDao().findAll().get(0) == savedLog,
                "操作日志追加或读取不完整");

        loadedReserve.setStatus(ReserveStatus.PASS);
        loadedReserve.setAuditTime(LocalDateTime.of(2026, 12, 8, 10, 2));
        DaoFactory.getReserveRecordDao().save();
        check(DaoFactory.getReserveRecordDao().findById("mysql-record").getStatus() == ReserveStatus.PASS
                && DaoFactory.getReserveRecordDao().existsPassedByResourceId("mysql-resource"),
                "预约状态更新和查询不完整");

        User duplicate = new User("mysql-user", "duplicate-pass", UserRole.STUDENT,
                LocalDateTime.of(2026, 12, 8, 10, 4));
        try {
            DaoFactory.getUserDao().add(duplicate);
            DaoFactory.getUserDao().save();
            throw new AssertionError("预期重复主键保存失败");
        } catch (DataAccessException expected) {
            check(expected.getMessage().contains("数据库保存失败"), "数据库保存错误提示不明确");
            check(expected.getCause() == null || !expected.getCause().toString().contains("mysql-pass"),
                    "数据库错误原因泄露凭据");
            check(DaoFactory.getUserDao().findByUsername("mysql-user") != null
                    && DaoFactory.getUserDao().findByUsername("mysql-user") == savedUser,
                    "失败保存前内存集合被提前清空");
        } finally {
            DaoFactory.getUserDao().remove(duplicate);
        }
        DaoFactory.getUserDao().save();
        check(DaoFactory.getUserDao().findByUsername("mysql-user") == savedUser,
                "失败保存重试后用户集合未恢复");

        try {
            OperationLogRecord duplicateLog = new OperationLogRecord("mysql-log", "mysql-user",
                    LocalDateTime.of(2026, 12, 8, 10, 3), "dao.jdbc.DBUserDao.add",
                    "重复日志", "", "失败", "");
            DaoFactory.getOperationLogDao().append(duplicateLog);
            throw new AssertionError("预期重复日志编号失败");
        } catch (DataAccessException expected) {
            check(expected.getMessage().contains("操作日志编号重复"), "日志重复约束未按内存契约处理");
            check(DaoFactory.getOperationLogDao().findAll().size() == 1, "失败日志改变了内存集合");
        }
        writeSnapshot();
    }

    private static void writeSnapshot() throws java.io.IOException {
        Files.write(Paths.get("snapshot.txt"),
                ("1:"
                        + DaoFactory.getResourceDao().findAll().size() + ":"
                        + DaoFactory.getReserveRecordDao().findAll().size() + ":"
                        + DaoFactory.getOperationLogDao().findAll().size()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void expectDataFailure(Runnable operation) {
        try {
            operation.run();
        } catch (DataAccessException e) {
            check(e.getMessage() != null && e.getMessage().contains("失败"), "错误提示不清晰");
            check(!e.getMessage().contains("SENTINEL_SECRET"), "错误提示泄露了密码");
            check(e.getCause() == null || !e.getCause().toString().contains("SENTINEL_SECRET"),
                    "错误原因泄露了密码");
            System.out.println("EXPECTED " + e.getMessage());
            return;
        }
        throw new AssertionError("预期 DataAccessException，但操作成功");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // Fault injection checks error translation only; it is not a MySQL integration test.
    public static final class FailingDriver implements Driver {
        static {
            try {
                DriverManager.registerDriver(new FailingDriver());
            } catch (SQLException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        @Override
        public Connection connect(String url, Properties info) throws SQLException {
            if (!acceptsURL(url)) {
                return null;
            }
            if (url.endsWith("connection")) {
                throw new SQLException("SENTINEL_SECRET", "08001");
            }
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        if ("createStatement".equals(method.getName())) {
                            throw new SQLException("SENTINEL_SECRET", "42000");
                        }
                        if ("close".equals(method.getName())) {
                            return null;
                        }
                        throw new UnsupportedOperationException(method.getName());
                    });
        }

        @Override
        public boolean acceptsURL(String url) {
            return url != null && url.startsWith("jdbc:task19:");
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }
    }
}
