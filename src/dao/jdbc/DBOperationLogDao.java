package dao.jdbc;

import common.exception.DataAccessException;
import dao.base.CachedOperationLogDao;
import entity.OperationLogRecord;
import utils.JdbcUtil;

import java.sql.*;
import java.util.List;

/**
 * 基于 {@code operation_logs} 表的追加式操作日志 JDBC DAO。
 * <p>
 * 首次获取单例时按 {@code log_order} 加载全部日志；加载失败或持久化追加失败后，DAO 会将异常
 * 保存为不可用状态，后续读取和追加继续抛出该异常。追加时先校验并插入数据库，成功后才同步内存集合。
 */
public final class DBOperationLogDao extends CachedOperationLogDao {
    private static final String INVALID = "操作日志记录格式错误，未写入日志。";
    private static final String DUPLICATE = "操作日志编号重复，未写入日志。";
    private static final String SELECT = "SELECT log_id, username, operate_time, "
            + "method_full_name, operation_desc, params, result_info, exception_msg "
            + "FROM operation_logs ORDER BY log_order";
    private static final String INSERT = "INSERT INTO operation_logs "
            + "(log_id, username, operate_time, method_full_name, operation_desc, params, "
            + "result_info, exception_msg) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static DBOperationLogDao instance;
    private final JdbcUtil.Settings settings;

    /**
     * 从数据库加载操作日志并保存连接配置。
     *
     * @param settings JDBC 连接配置
     */
    private DBOperationLogDao(JdbcUtil.Settings settings) {
        super(load(settings));
        this.settings = settings;
    }

    /**
     * 使用首次调用提供的配置创建并返回操作日志 DAO 单例。
     *
     * @param settings JDBC 连接配置
     * @return 全局共享的操作日志 DAO 实例
     */
    public static synchronized DBOperationLogDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBOperationLogDao(settings);
        return instance;
    }

    /**
     * 查询并构造操作日志加载快照。
     *
     * @param settings JDBC 连接配置
     * @return 加载成功或包含失败异常的操作日志快照
     */
    private static Snapshot load(JdbcUtil.Settings settings) {
        try {
            List<OperationLogRecord> records =
                    JdbcStorage.load(settings, SELECT, DBOperationLogDao::read, "日志读取");
            return Snapshot.success(records);
        } catch (DataAccessException e) {
            return Snapshot.failure(e);
        } catch (RuntimeException e) {
            return Snapshot.failure(JdbcUtil.failure("日志读取", e));
        }
    }

    /**
     * 将结果集当前行映射为操作日志记录。
     *
     * @param result 已定位到当前行的结果集
     * @return 操作日志记录
     * @throws SQLException 读取列值失败时抛出
     */
    private static OperationLogRecord read(ResultSet result) throws SQLException {
        return new OperationLogRecord(result.getString("log_id"), result.getString("username"),
                result.getTimestamp("operate_time").toLocalDateTime(),
                result.getString("method_full_name"), result.getString("operation_desc"),
                result.getString("params"), result.getString("result_info"),
                result.getString("exception_msg"));
    }

    /**
     * {@inheritDoc}
     */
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
}
