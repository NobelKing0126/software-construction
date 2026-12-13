package dao.jdbc;
import dao.ReserveRecordDao;
import dao.base.CachedDao;
import entity.ReserveRecord;
import enums.ReserveStatus;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import utils.JdbcUtil;
public final class DBReserveRecordDao extends CachedDao<ReserveRecord> implements ReserveRecordDao {
    private static DBReserveRecordDao instance;
    private DBReserveRecordDao(JdbcUtil.Settings settings) {
        super(JdbcStorage.load(settings,
                        "SELECT record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time FROM reserve_records ORDER BY sort_order",
                        DBReserveRecordDao::read, "读取"),
                items -> JdbcStorage.save(settings, "reserve_records",
                        "INSERT INTO reserve_records (sort_order, record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        items, DBReserveRecordDao::bind));
    }
    public static synchronized DBReserveRecordDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBReserveRecordDao(settings); return instance;
    }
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
    @Override
    public ReserveRecord findById(String id) { return findFirst(record -> record.getRecordId().equals(id)); }
    @Override
    public boolean existsPassedByResourceId(String resourceId) {
        return findFirst(record -> record.getResourceId().equals(resourceId)
                && record.getStatus() == ReserveStatus.PASS) != null;
    }
}
