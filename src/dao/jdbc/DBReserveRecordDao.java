package dao.jdbc;

import dao.ReserveRecordDao;
import dao.base.CachedDao;
import entity.ReserveRecord;
import enums.ReserveStatus;
import utils.JdbcUtil;

import java.sql.*;

/**
 * 基于 {@code reserve_records} 表的预约记录 JDBC DAO。
 * <p>
 * 首次获取单例时按 {@code sort_order} 加载全部预约到内存，之后的增删改由
 * {@link JdbcStorage#save} 在一个事务中整表写回；查询返回共享实体。
 */
public final class DBReserveRecordDao extends CachedDao<ReserveRecord> implements ReserveRecordDao {
    private static DBReserveRecordDao instance;

    /**
     * 从数据库加载预约记录并配置事务性整表保存回调。
     *
     * @param settings JDBC 连接配置
     * @throws common.exception.DataAccessException 预约数据读取或映射失败时抛出
     */
    private DBReserveRecordDao(JdbcUtil.Settings settings) {
        super(JdbcStorage.load(settings,
                        "SELECT record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time FROM reserve_records ORDER BY sort_order",
                        DBReserveRecordDao::read, "读取"),
                items -> JdbcStorage.save(settings, "reserve_records",
                        "INSERT INTO reserve_records (sort_order, record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        items, DBReserveRecordDao::bind));
    }

    /**
     * 使用首次调用提供的配置创建并返回预约记录 DAO 单例。
     *
     * @param settings JDBC 连接配置
     * @return 全局共享的预约记录 DAO 实例
     */
    public static synchronized DBReserveRecordDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBReserveRecordDao(settings);
        return instance;
    }

    /**
     * 将结果集当前行映射为预约记录实体。
     *
     * @param result 已定位到当前行的结果集
     * @return 预约记录实体
     * @throws SQLException 读取列值失败时抛出
     */
    private static ReserveRecord read(ResultSet result) throws SQLException {
        ReserveRecord record = new ReserveRecord(result.getString("record_id"),
                result.getString("resource_id"), result.getString("applicant_username"),
                result.getTimestamp("apply_time").toLocalDateTime(),
                result.getTimestamp("reserve_start_time").toLocalDateTime(),
                result.getTimestamp("reserve_end_time").toLocalDateTime(),
                ReserveStatus.valueOf(result.getString("status")), result.getString("remark"));
        record.setRejectReason(result.getString("reject_reason"));
        Timestamp audit = result.getTimestamp("audit_time");
        record.setAuditTime(audit == null ? null : audit.toLocalDateTime());
        return record;
    }

    /**
     * 将预约记录字段绑定到插入语句。
     *
     * @param statement 预约表插入语句
     * @param record 待插入预约记录
     * @param order 预约列表中的顺序索引
     * @throws SQLException 绑定参数失败时抛出
     */
    private static void bind(PreparedStatement statement, ReserveRecord record, int order)
            throws SQLException {
        int i = 1;
        statement.setInt(i++, order);
        statement.setString(i++, record.getRecordId());
        statement.setString(i++, record.getResourceId());
        statement.setString(i++, record.getApplicantUsername());
        statement.setTimestamp(i++, Timestamp.valueOf(record.getApplyTime()));
        statement.setTimestamp(i++, Timestamp.valueOf(record.getReserveStartTime()));
        statement.setTimestamp(i++, Timestamp.valueOf(record.getReserveEndTime()));
        statement.setString(i++, record.getStatus().name());
        statement.setString(i++, record.getRemark());
        statement.setString(i++, record.getRejectReason());
        if (record.getAuditTime() == null) {
            statement.setNull(i, Types.TIMESTAMP);
        } else {
            statement.setTimestamp(i, Timestamp.valueOf(record.getAuditTime()));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReserveRecord findById(String id) {
        return findFirst(record -> record.getRecordId().equals(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean existsPassedByResourceId(String resourceId) {
        return findFirst(record -> record.getResourceId().equals(resourceId)
                && record.getStatus() == ReserveStatus.PASS) != null;
    }
}
