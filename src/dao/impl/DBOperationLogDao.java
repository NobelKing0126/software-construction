package dao.impl;
import common.DataAccessException;
import entity.OperationLogRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
// Append-only JDBC log implementation. Target runtime: Temurin JDK 8.
public final class DBOperationLogDao extends AbstractOperationLogDao {
    private static final String INVALID = "操作日志记录格式错误，未写入日志。";
    private static final String DUPLICATE = "操作日志编号重复，未写入日志。";
    private static final String INSERT = "INSERT INTO operation_logs "
            + "(log_id, username, operate_time, method_full_name, operation_desc, params, "
            + "result_info, exception_msg) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static DBOperationLogDao instance;
    private final JdbcUtil.Settings settings;
    private DBOperationLogDao(JdbcUtil.Settings settings) {
        super(load(settings));
        this.settings = settings;
    }
    public static synchronized DBOperationLogDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBOperationLogDao(settings);
        return instance;
    }
    @Override
    public void append(OperationLogRecord record) {
        appendRecord(record, INVALID, DUPLICATE, value -> {
            try (Connection connection = JdbcUtil.open(settings);
                    PreparedStatement statement = connection.prepareStatement(INSERT)) {
                int i = 1;
                statement.setString(i++, value.getLogId());
                statement.setString(i++, value.getUsername());
                statement.setTimestamp(i++, Timestamp.valueOf(value.getOperateTime()));
                statement.setString(i++, value.getMethodFullName());
                statement.setString(i++, value.getOperationDesc());
                statement.setString(i++, value.getParams());
                statement.setString(i++, value.getResultInfo());
                statement.setString(i, value.getExceptionMsg());
                statement.executeUpdate();
            } catch (DataAccessException e) {
                throw e;
            } catch (SQLException | RuntimeException e) {
                throw JdbcUtil.failure("日志追加", e);
            }
        });
    }
    private static Snapshot load(JdbcUtil.Settings settings) {
        List<OperationLogRecord> records = new ArrayList<OperationLogRecord>();
        try (Connection connection = JdbcUtil.open(settings);
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SELECT log_id, username, operate_time, "
                        + "method_full_name, operation_desc, params, result_info, exception_msg "
                        + "FROM operation_logs ORDER BY log_order")) {
            while (result.next()) {
                records.add(new OperationLogRecord(result.getString("log_id"),
                        result.getString("username"),
                        result.getTimestamp("operate_time").toLocalDateTime(),
                        result.getString("method_full_name"),
                        result.getString("operation_desc"), result.getString("params"),
                        result.getString("result_info"), result.getString("exception_msg")));
            }
            return Snapshot.success(records);
        } catch (DataAccessException e) {
            return Snapshot.failure(e);
        } catch (SQLException | RuntimeException e) {
            return Snapshot.failure(JdbcUtil.failure("日志读取", e));
        }
    }
}
