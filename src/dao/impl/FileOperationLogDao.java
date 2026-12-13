package dao.impl;
import common.DataAccessException;
import entity.OperationLogRecord;
import utils.FileUtil;
import utils.TextUtil;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
// Append-only file implementation. Target runtime: Temurin JDK 8.
public final class FileOperationLogDao extends AbstractOperationLogDao {
    private static final String FILE_NAME = "operation_log.txt";
    private static final String INVALID = "操作日志记录格式错误，未写入日志。";
    private static final int FIELD_COUNT = 8;
    private static final int LOG_ID = 0, USERNAME = 1, OPERATE_TIME = 2, METHOD = 3;
    private static final int DESCRIPTION = 4, PARAMS = 5, RESULT = 6, EXCEPTION = 7;
    private static FileOperationLogDao instance;
    private FileOperationLogDao() {
        super(load());
    }
    public static synchronized FileOperationLogDao getInstance() {
        if (instance == null) instance = new FileOperationLogDao();
        return instance;
    }
    @Override
    public void append(OperationLogRecord record) {
        appendRecord(record, INVALID, INVALID, value -> {
            try {
                FileUtil.appendLine(FILE_NAME, format(value));
            } catch (IOException | RuntimeException e) {
                throw new DataAccessException(
                        "操作日志追加失败，日志功能暂不可用，请管理员检查 operation_log.txt。", e);
            }
        });
    }
    private static Snapshot load() {
        try {
            List<OperationLogRecord> records = new ArrayList<OperationLogRecord>();
            Set<String> ids = new HashSet<String>();
            for (String line : FileUtil.readLines(FILE_NAME)) {
                OperationLogRecord record = parse(line);
                if (!ids.add(record.getLogId())) {
                    throw new IllegalArgumentException("操作日志编号重复。");
                }
                records.add(record);
            }
            return Snapshot.success(records);
        } catch (IOException | RuntimeException e) {
            return Snapshot.failure(new DataAccessException(
                    "操作日志加载失败，日志功能暂不可用，请管理员检查 operation_log.txt。", e));
        }
    }
    private static OperationLogRecord parse(String line) {
        String[] fields = TextUtil.splitRecord(line, true);
        if (fields.length != FIELD_COUNT || fields[OPERATE_TIME] == null) {
            throw new IllegalArgumentException("操作日志字段格式错误。");
        }
        OperationLogRecord record = new OperationLogRecord(fields[LOG_ID], fields[USERNAME],
                LocalDateTime.parse(fields[OPERATE_TIME]), fields[METHOD], fields[DESCRIPTION],
                fields[PARAMS], fields[RESULT], fields[EXCEPTION]);
        if (!valid(record)) {
            throw new IllegalArgumentException("操作日志记录格式错误。");
        }
        return record;
    }
    private static String format(OperationLogRecord record) {
        return TextUtil.joinRecord(true, record.getLogId(), record.getUsername(),
                record.getOperateTime().toString(), record.getMethodFullName(),
                record.getOperationDesc(), record.getParams(), record.getResultInfo(),
                record.getExceptionMsg());
    }
}
