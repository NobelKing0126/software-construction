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

/**
 * 基于 {@code reserve.txt} 的预约记录 DAO。
 * <p>
 * 首次获取单例时由 {@link FileStorage} 加载全部记录到内存；加载同时兼容旧版八字段记录
 * 与包含审核信息的十字段记录，保存时统一写出十字段格式。
 */
public class FileReserveRecordDao extends CachedDao<ReserveRecord> implements ReserveRecordDao {
    private static final String FILE_NAME = "reserve.txt";
    private static final int OLD_FIELD_COUNT = 8, FULL_FIELD_COUNT = 10;
    private static final int RECORD_ID = 0, RESOURCE_ID = 1, APPLICANT = 2, APPLY_TIME = 3;
    private static final int START_TIME = 4, END_TIME = 5, STATUS = 6, REMARK = 7;
    private static final int REJECT_REASON = 8, AUDIT_TIME = 9;
    private static FileReserveRecordDao instance;

    /**
     * 加载预约记录文件并配置整表保存回调。
     *
     * @throws common.exception.DataAccessException 预约文件读取或解析失败时抛出
     */
    private FileReserveRecordDao() {
        super(FileStorage.load(FILE_NAME,
                        FileReserveRecordDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileReserveRecordDao::formatRecord));
    }

    /**
     * 获取预约记录 DAO 的线程安全懒加载单例。
     *
     * @return 全局共享的预约记录 DAO 实例
     */
    public static synchronized FileReserveRecordDao getInstance() {
        if (instance == null) instance = new FileReserveRecordDao();
        return instance;
    }

    /**
     * 将字段数组列表解析为预约记录集合。
     * <p>
     * 旧版八字段记录缺少驳回原因与审核时间时保留空值，不补造历史审核时间；
     * 新版十字段记录会恢复这两项审核信息。
     *
     * @param records 从预约文件读取的字段数组列表
     * @return 解析后的预约记录列表
     * @throws IllegalArgumentException 字段数量不合法、预约编号为空或重复、
     *                                  或预约状态无效时抛出
     * @throws java.time.format.DateTimeParseException 申请或预约时间格式无效时抛出
     */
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

    /**
     * 将预约记录实体格式化为十字段数组。
     *
     * @param record 待格式化的预约记录
     * @return 包含预约信息及审核信息十字段的数组，空字段以空字符串输出
     */
    private static String[] formatRecord(ReserveRecord record) {
        return new String[]{record.getRecordId(), record.getResourceId(),
                record.getApplicantUsername(), record.getApplyTime().toString(),
                record.getReserveStartTime().toString(), record.getReserveEndTime().toString(),
                record.getStatus().name(), record.getRemark() == null ? "" : record.getRemark(),
                record.getRejectReason() == null ? "" : record.getRejectReason(),
                record.getAuditTime() == null ? "" : record.getAuditTime().toString()};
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
