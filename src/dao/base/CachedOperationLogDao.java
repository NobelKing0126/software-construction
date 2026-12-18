package dao.base;

import common.exception.DataAccessException;
import dao.OperationLogDao;
import entity.OperationLogRecord;
import utils.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 操作日志 DAO 共用的内存缓存、可用性状态和追加校验逻辑。
 * <p>
 * 初始化时若加载失败，DAO 会保持不可用并继续抛出该异常；追加前校验必填字段和日志编号唯一性，
 * 仅在持久化追加成功后把记录加入内存集合。
 */
public abstract class CachedOperationLogDao implements OperationLogDao {
    private final List<OperationLogRecord> items = new ArrayList<>();
    private DataAccessException unavailable;

    /**
     * 使用加载快照初始化日志缓存和可用性状态。
     *
     * @param snapshot 日志加载结果快照
     */
    protected CachedOperationLogDao(Snapshot snapshot) {
        items.addAll(snapshot.records);
        unavailable = snapshot.failure;
    }

    /**
     * 判断操作日志记录是否满足持久化必填字段要求。
     *
     * @param record 待校验的操作日志记录
     * @return 日志编号、用户名、操作时间、方法名、操作描述均非空且异常信息非 {@code null} 时返回 {@code true}
     */
    protected static boolean valid(OperationLogRecord record) {
        return record != null && !TextUtil.isBlank(record.getLogId())
                && !TextUtil.isBlank(record.getUsername()) && record.getOperateTime() != null
                && !TextUtil.isBlank(record.getMethodFullName())
                && !TextUtil.isBlank(record.getOperationDesc())
                && record.getExceptionMsg() != null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final List<OperationLogRecord> findAll() {
        synchronized (items) {
            ensureAvailable();
            return new ArrayList<>(items);
        }
    }

    /**
     * 校验记录并在持久化成功后追加到内存缓存。
     *
     * @param record 待追加的操作日志记录
     * @param invalidMessage 记录字段无效时写入异常的提示信息
     * @param duplicateMessage 日志编号重复时写入异常的提示信息
     * @param persistence 将记录追加到持久化存储的回调
     * @throws DataAccessException DAO 不可用、记录无效、日志编号重复或持久化失败时抛出
     */
    protected final void appendRecord(OperationLogRecord record, String invalidMessage,
                                      String duplicateMessage, Consumer<OperationLogRecord> persistence) {
        synchronized (items) {
            ensureAvailable();
            if (!valid(record)) {
                throw new DataAccessException(invalidMessage, null);
            }
            for (OperationLogRecord item : items) {
                if (item.getLogId().equals(record.getLogId())) {
                    throw new DataAccessException(duplicateMessage, null);
                }
            }
            try {
                persistence.accept(record);
            } catch (DataAccessException e) {
                unavailable = e;
                throw e;
            }
            items.add(record);
        }
    }

    /**
     * 检查当前日志存储是否可用。
     *
     * @throws DataAccessException 初始化加载失败后保存的异常
     */
    private void ensureAvailable() {
        if (unavailable != null) {
            throw unavailable;
        }
    }

    /**
     * 操作日志的加载结果快照。
     */
    protected static final class Snapshot {
        private final List<OperationLogRecord> records;
        private final DataAccessException failure;

        /**
         * 创建加载快照。
         *
         * @param records 已加载的操作日志记录
         * @param failure 加载失败异常；加载成功时为 {@code null}
         */
        private Snapshot(List<OperationLogRecord> records, DataAccessException failure) {
            this.records = records;
            this.failure = failure;
        }

        /**
         * 创建加载成功的快照。
         *
         * @param records 已加载的操作日志记录
         * @return 可用的日志快照
         */
        public static Snapshot success(List<OperationLogRecord> records) {
            return new Snapshot(records, null);
        }

        /**
         * 创建加载失败的快照。
         *
         * @param failure 导致日志存储不可用的异常
         * @return 不可用的日志快照
         */
        public static Snapshot failure(DataAccessException failure) {
            return new Snapshot(new ArrayList<>(), failure);
        }
    }
}
