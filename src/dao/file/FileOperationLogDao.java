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

/**
 * 基于 {@code operation_log.txt} 的追加式操作日志 DAO。
 * <p>
 * 首次获取单例时读取并校验全部日志；加载失败或持久化追加失败后，DAO 会将异常保存为
 * 不可用状态，后续读取和追加继续抛出该异常。追加成功时先写文件末尾，再同步内存集合。
 */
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

    /**
     * 加载操作日志文件并创建内存快照。
     */
    private FileOperationLogDao() {
        super(load());
    }

    /**
     * 获取文件操作日志 DAO 的线程安全懒加载单例。
     *
     * @return 全局共享的文件操作日志 DAO 实例
     */
    public static synchronized FileOperationLogDao getInstance() {
        if (instance == null) instance = new FileOperationLogDao();
        return instance;
    }

    /**
     * 读取操作日志文件并校验编号唯一性。
     *
     * @return 加载成功或包含失败异常的日志快照
     */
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

    /**
     * 解析一行操作日志文本。
     *
     * @param line 已按转义规则编码的单行日志
     * @return 解析并校验后的操作日志记录
     * @throws IllegalArgumentException 字段数量、必填字段或记录校验无效时抛出
     * @throws java.time.format.DateTimeParseException 操作时间格式无效时抛出
     */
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

    /**
     * 将操作日志记录编码为一行文本。
     *
     * @param record 待编码的操作日志记录
     * @return 使用转义规则连接八个字段后的单行文本
     */
    private static String format(OperationLogRecord record) {
        return TextUtil.joinRecord(true, record.getLogId(), record.getUsername(),
                record.getOperateTime().toString(), record.getMethodFullName(),
                record.getOperationDesc(), record.getParams(), record.getResultInfo(),
                record.getExceptionMsg());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void append(OperationLogRecord record) {
        appendRecord(record, INVALID, INVALID,
                value -> FileStorage.appendLine(FILE_NAME, format(value), APPEND_FAILURE));
    }
}
