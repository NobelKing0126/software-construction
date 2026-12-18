package utils;

import common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// JDBC connection and safe error messages. Compiled with Temurin JDK 8.
public final class JdbcUtil {
    private JdbcUtil() {
    }

    public static Connection open(Settings settings) {
        if (settings.driver.isEmpty() || settings.url.isEmpty() || settings.user.isEmpty()) {
            throw new DataAccessException("数据库连接失败：连接参数不完整。", null);
        }
        try {
            Class.forName(settings.driver);
        } catch (ClassNotFoundException e) {
            throw new DataAccessException("数据库驱动加载失败。", e);
        }
        try {
            return DriverManager.getConnection(settings.url, settings.user, settings.password);
        } catch (SQLException e) {
            throw failure("连接", e);
        }
    }

    public static DataAccessException failure(String operation, Throwable cause) {
        Throwable safeCause;
        if (cause instanceof SQLException) {
            SQLException sql = (SQLException) cause;
            String state = sql.getSQLState();
            if (state == null || !state.matches("[0-9A-Z]{5}")) {
                state = "unknown";
            }
            safeCause = new SQLException("SQLState=" + state, state, sql.getErrorCode());
        } else {
            safeCause = new IllegalStateException("数据库记录或操作格式无效。");
        }
        return new DataAccessException("数据库" + operation + "失败，请管理员检查连接、表结构和数据。", safeCause);
    }

    public static final class Settings {
        private final String driver;
        private final String url;
        private final String user;
        private final String password;

        public Settings(String driver, String url, String user, String password) {
            this.driver = driver == null ? "" : driver.trim();
            this.url = url == null ? "" : url.trim();
            this.user = user == null ? "" : user.trim();
            this.password = password == null ? "" : password;
        }
    }
}
