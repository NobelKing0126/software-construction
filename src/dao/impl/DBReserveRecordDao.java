package dao.impl;

import dao.ReserveRecordDao;
import entity.ReserveRecord;
import enums.ReserveStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;

// MySQL implementation of the existing in-memory ReserveRecordDao contract. Temurin JDK 8.
public final class DBReserveRecordDao extends AbstractJdbcDao<ReserveRecord> implements ReserveRecordDao {
    private static DBReserveRecordDao instance;

    private DBReserveRecordDao() {
        super("reserve_records",
                "SELECT record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time FROM reserve_records ORDER BY sort_order",
                "INSERT INTO reserve_records (sort_order, record_id, resource_id, applicant_username, apply_time, reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                DBReserveRecordDao::read, DBReserveRecordDao::bind);
    }

    public static synchronized DBReserveRecordDao getInstance() {
        if (instance == null) {
            instance = new DBReserveRecordDao();
        }
        return instance;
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
        statement.setInt(1, order);
        statement.setString(2, record.getRecordId());
        statement.setString(3, record.getResourceId());
        statement.setString(4, record.getApplicantUsername());
        statement.setTimestamp(5, Timestamp.valueOf(record.getApplyTime()));
        statement.setTimestamp(6, Timestamp.valueOf(record.getReserveStartTime()));
        statement.setTimestamp(7, Timestamp.valueOf(record.getReserveEndTime()));
        statement.setString(8, record.getStatus().name());
        statement.setString(9, record.getRemark());
        statement.setString(10, record.getRejectReason());
        if (record.getAuditTime() == null) {
            statement.setNull(11, Types.TIMESTAMP);
        } else {
            statement.setTimestamp(11, Timestamp.valueOf(record.getAuditTime()));
        }
    }

    @Override
    public ReserveRecord findById(String id) {
        return findFirst(record -> record.getRecordId().equals(id));
    }

    @Override
    public boolean existsPassedByResourceId(String resourceId) {
        return findFirst(record -> record.getResourceId().equals(resourceId)
                && record.getStatus() == ReserveStatus.PASS) != null;
    }
}
