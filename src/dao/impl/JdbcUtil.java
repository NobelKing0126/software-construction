package dao.impl;

import common.DataAccessException;
import utils.ConfigUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// JDBC connection and safe error messages. Compiled with Temurin JDK 8.
final class JdbcUtil {
    private JdbcUtil() {
    }

    static Connection open() {
        String driver = ConfigUtil.get("db.driver").trim();
        String url = ConfigUtil.get("db.url").trim();
        String user = ConfigUtil.get("db.user").trim();
        if (driver.isEmpty() || url.isEmpty() || user.isEmpty()) {
            throw new DataAccessException("数据库连接失败：配置不完整，请管理员检查 application.properties。", null);
        }
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new DataAccessException("数据库驱动加载失败，请管理员检查 JDBC 驱动。", e);
        }
        try {
            return DriverManager.getConnection(url, user, ConfigUtil.get("db.password"));
        } catch (SQLException e) {
            throw failure("连接", e);
        }
    }

    static DataAccessException failure(String operation, Throwable cause) {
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
        return new DataAccessException("数据库" + operation + "失败，请管理员检查数据库服务、表结构和配置。", safeCause);
    }
}
