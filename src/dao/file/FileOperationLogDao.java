package dao.file;

import common.exception.DataAccessException;
import dao.base.CachedOperationLogDao;
import entity.OperationLogRecord;
import utils.TextUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class FileOperationLogDao extends CachedOperationLogDao {
    private static final String FILE_NAME = "operation_log.txt";
    private static final String INVALID = "操作日志记录格式错误，未写入日志。";
    private static final String LOAD_FAILURE =
            "操作日志加载失败，日志功能暂不可用，请管理员检查 operation_log.txt。";
    private static final String APPEND_FAILURE =
            "操作日志追加失败，日志功能暂不可用，请管理员检查 operation_log.txt。";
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

    private static Snapshot load() {
        try {
            List<OperationLogRecord> records = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (String line : FileStorage.readLines(FILE_NAME, LOAD_FAILURE)) {
                OperationLogRecord record = parse(line);
                if (!ids.add(record.getLogId())) {
                    throw new IllegalArgumentException("操作日志编号重复。");
                }
                records.add(record);
            }
            return Snapshot.success(records);
        } catch (DataAccessException e) {
            return Snapshot.failure(e);
        } catch (RuntimeException e) {
            return Snapshot.failure(new DataAccessException(LOAD_FAILURE, e));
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

    @Override
    public void append(OperationLogRecord record) {
        appendRecord(record, INVALID, INVALID,
                value -> FileStorage.appendLine(FILE_NAME, format(value), APPEND_FAILURE));
    }
}
