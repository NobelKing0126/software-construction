package dao.impl;

import common.DataAccessException;
import dao.OperationLogDao;
import entity.OperationLogRecord;
import utils.TextUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
/** Shared append-only log cache, availability state and duplicate checks. */
abstract class AbstractOperationLogDao implements OperationLogDao {
    protected static final class Snapshot {
        private final List<OperationLogRecord> records;
        private final DataAccessException failure;
        private Snapshot(List<OperationLogRecord> records, DataAccessException failure) {
            this.records = records;
            this.failure = failure;
        }
        protected static Snapshot success(List<OperationLogRecord> records) {
            return new Snapshot(records, null);
        }
        protected static Snapshot failure(DataAccessException failure) {
            return new Snapshot(new ArrayList<OperationLogRecord>(), failure);
        }
    }
    private final List<OperationLogRecord> items = new ArrayList<OperationLogRecord>();
    private DataAccessException unavailable;
    protected AbstractOperationLogDao(Snapshot snapshot) {
        items.addAll(snapshot.records);
        unavailable = snapshot.failure;
    }
    @Override
    public final List<OperationLogRecord> findAll() {
        synchronized (items) {
            ensureAvailable();
            return new ArrayList<OperationLogRecord>(items);
        }
    }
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
    protected static boolean valid(OperationLogRecord record) {
        return record != null && !TextUtil.isBlank(record.getLogId())
                && !TextUtil.isBlank(record.getUsername()) && record.getOperateTime() != null
                && !TextUtil.isBlank(record.getMethodFullName())
                && !TextUtil.isBlank(record.getOperationDesc())
                && record.getExceptionMsg() != null;
    }
    private void ensureAvailable() {
        if (unavailable != null) {
            throw unavailable;
        }
    }
}
