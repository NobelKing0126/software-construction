import common.DataAccessException;
import dao.DaoFactory;
import dao.OperationLogDao;
import dao.impl.FileOperationLogDao;
import dao.impl.FileReserveRecordDao;
import dao.impl.FileResourceDao;
import dao.impl.FileUserDao;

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
