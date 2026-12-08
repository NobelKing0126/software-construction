package dao.impl;

import dao.ReserveRecordDao;
import entity.ReserveRecord;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileReserveRecordDao extends AbstractFileDao<ReserveRecord> implements ReserveRecordDao {
    private static final String FILE_NAME = "reserve.txt";
    private static FileReserveRecordDao instance;

    private FileReserveRecordDao() {
        super(FILE_NAME, FileReserveRecordDao::parseRecords, FileReserveRecordDao::formatRecord);
    }

    public static synchronized FileReserveRecordDao getInstance() {
        if (instance == null) {
            instance = new FileReserveRecordDao();
        }
        return instance;
    }

    private static List<ReserveRecord> parseRecords(List<String[]> records) {
        List<ReserveRecord> reserves = new ArrayList<ReserveRecord>();
        Set<String> ids = new HashSet<String>();
        for (String[] fields : records) {
            if ((fields.length != 8 && fields.length != 10) || fields[0].isEmpty()
                    || !ids.add(fields[0])) {
                throw new IllegalArgumentException("预约数据文件格式错误。");
            }
            ReserveRecord record = new ReserveRecord(fields[0], fields[1], fields[2],
                    LocalDateTime.parse(fields[3]), LocalDateTime.parse(fields[4]),
                    LocalDateTime.parse(fields[5]), ReserveStatus.valueOf(fields[6]), fields[7]);
            // V3.1 的八字段记录没有审核信息，保留空值，不补造历史时间。
            if (fields.length == 10) {
                record.setRejectReason(fields[8]);
                if (!fields[9].isEmpty()) {
                    record.setAuditTime(LocalDateTime.parse(fields[9]));
                }
            }
            reserves.add(record);
        }
        return reserves;
    }

    private static String[] formatRecord(ReserveRecord record) {
        return new String[] {record.getRecordId(), record.getResourceId(),
                record.getApplicantUsername(), record.getApplyTime().toString(),
                record.getReserveStartTime().toString(), record.getReserveEndTime().toString(),
                record.getStatus().name(), record.getRemark() == null ? "" : record.getRemark(),
                record.getRejectReason() == null ? "" : record.getRejectReason(),
                record.getAuditTime() == null ? "" : record.getAuditTime().toString()};
    }

    @Override
    public List<ReserveRecord> findAll() {
        synchronized (items) {
            return new ArrayList<ReserveRecord>(items);
        }
    }

    @Override
    public ReserveRecord findById(String id) {
        return findFirst(record -> record.getRecordId().equals(id));
    }

    @Override
    public void remove(ReserveRecord record) {
        synchronized (items) {
            items.remove(record);
        }
    }

    @Override
    public boolean existsPassedByResourceId(String resourceId) {
        return findFirst(record -> record.getResourceId().equals(resourceId)
                && record.getStatus() == ReserveStatus.PASS) != null;
    }
}
