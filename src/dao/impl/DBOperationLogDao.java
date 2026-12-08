package dao.impl;

import common.DataAccessException;
import dao.OperationLogDao;
import entity.OperationLogRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

// Append-only JDBC operation log; the existing async adapter calls this DAO. Temurin JDK 8.
public final class DBOperationLogDao implements OperationLogDao {
    private static DBOperationLogDao instance;
    private final List<OperationLogRecord> items = new ArrayList<OperationLogRecord>();
    private DataAccessException unavailable;

    private DBOperationLogDao() {
        List<OperationLogRecord> loaded = new ArrayList<OperationLogRecord>();
        try (Connection connection = JdbcUtil.open();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SELECT log_id, username, operate_time, method_full_name, operation_desc, params, result_info, exception_msg FROM operation_logs ORDER BY log_order")) {
            while (result.next()) {
                loaded.add(new OperationLogRecord(result.getString("log_id"), result.getString("username"),
                        result.getTimestamp("operate_time").toLocalDateTime(),
                        result.getString("method_full_name"), result.getString("operation_desc"),
                        result.getString("params"), result.getString("result_info"),
                        result.getString("exception_msg")));
            }
            items.addAll(loaded);
        } catch (DataAccessException e) {
            unavailable = e;
        } catch (SQLException | RuntimeException e) {
            unavailable = JdbcUtil.failure("日志读取", e);
        }
    }

    public static synchronized DBOperationLogDao getInstance() {
        if (instance == null) {
            instance = new DBOperationLogDao();
        }
        return instance;
    }

    @Override
    public void append(OperationLogRecord record) {
        synchronized (items) {
            ensureAvailable();
            if (record == null || blank(record.getLogId()) || blank(record.getUsername())
                    || record.getOperateTime() == null || blank(record.getMethodFullName())
                    || blank(record.getOperationDesc()) || record.getExceptionMsg() == null) {
                throw new DataAccessException("操作日志记录格式错误，未写入日志。", null);
            }
            for (OperationLogRecord item : items) {
                if (item.getLogId().equals(record.getLogId())) {
                    throw new DataAccessException("操作日志编号重复，未写入日志。", null);
                }
            }
            try (Connection connection = JdbcUtil.open();
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO operation_logs (log_id, username, operate_time, method_full_name, operation_desc, params, result_info, exception_msg) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                statement.setString(1, record.getLogId());
                statement.setString(2, record.getUsername());
                statement.setTimestamp(3, Timestamp.valueOf(record.getOperateTime()));
                statement.setString(4, record.getMethodFullName());
                statement.setString(5, record.getOperationDesc());
                statement.setString(6, record.getParams());
                statement.setString(7, record.getResultInfo());
                statement.setString(8, record.getExceptionMsg());
                statement.executeUpdate();
            } catch (SQLException | RuntimeException e) {
                unavailable = e instanceof DataAccessException ? (DataAccessException) e
                        : JdbcUtil.failure("日志追加", e);
                throw unavailable;
            }
            items.add(record);
        }
    }

    @Override
    public List<OperationLogRecord> findAll() {
        synchronized (items) {
            ensureAvailable();
            return new ArrayList<OperationLogRecord>(items);
        }
    }

    private void ensureAvailable() {
        if (unavailable != null) {
            throw unavailable;
        }
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
