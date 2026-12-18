package dao.file;

import dao.ReserveRecordDao;
import dao.base.CachedDao;
import entity.ReserveRecord;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileReserveRecordDao extends CachedDao<ReserveRecord> implements ReserveRecordDao {
    private static final String FILE_NAME = "reserve.txt";
    private static final int OLD_FIELD_COUNT = 8, FULL_FIELD_COUNT = 10;
    private static final int RECORD_ID = 0, RESOURCE_ID = 1, APPLICANT = 2, APPLY_TIME = 3;
    private static final int START_TIME = 4, END_TIME = 5, STATUS = 6, REMARK = 7;
    private static final int REJECT_REASON = 8, AUDIT_TIME = 9;
    private static FileReserveRecordDao instance;

    private FileReserveRecordDao() {
        super(FileStorage.load(FILE_NAME,
                        FileReserveRecordDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileReserveRecordDao::formatRecord));
    }

    public static synchronized FileReserveRecordDao getInstance() {
        if (instance == null) instance = new FileReserveRecordDao();
        return instance;
    }

    private static List<ReserveRecord> parseRecords(List<String[]> records) {
        List<ReserveRecord> reserves = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (String[] fields : records) {
            if ((fields.length != OLD_FIELD_COUNT && fields.length != FULL_FIELD_COUNT)
                    || fields[RECORD_ID].isEmpty() || !ids.add(fields[RECORD_ID])) {
                throw new IllegalArgumentException("预约数据文件格式错误。");
            }
            ReserveRecord record = new ReserveRecord(fields[RECORD_ID], fields[RESOURCE_ID],
                    fields[APPLICANT], LocalDateTime.parse(fields[APPLY_TIME]),
                    LocalDateTime.parse(fields[START_TIME]), LocalDateTime.parse(fields[END_TIME]),
                    ReserveStatus.valueOf(fields[STATUS]), fields[REMARK]);
            // V3.1 的八字段记录没有审核信息，保留空值，不补造历史时间。
            if (fields.length == FULL_FIELD_COUNT) {
                record.setRejectReason(fields[REJECT_REASON]);
                if (!fields[AUDIT_TIME].isEmpty()) {
                    record.setAuditTime(LocalDateTime.parse(fields[AUDIT_TIME]));
                }
            }
            reserves.add(record);
        }
        return reserves;
    }

    private static String[] formatRecord(ReserveRecord record) {
        return new String[]{record.getRecordId(), record.getResourceId(),
                record.getApplicantUsername(), record.getApplyTime().toString(),
                record.getReserveStartTime().toString(), record.getReserveEndTime().toString(),
                record.getStatus().name(), record.getRemark() == null ? "" : record.getRemark(),
                record.getRejectReason() == null ? "" : record.getRejectReason(),
                record.getAuditTime() == null ? "" : record.getAuditTime().toString()};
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
