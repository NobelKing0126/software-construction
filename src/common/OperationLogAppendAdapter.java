package common;

import java.util.function.Supplier;

import dao.OperationLogDao;
import entity.OperationLogRecord;

// 将同步日志DAO的append(record)调用适配成线程池接收的Runnable；Temurin JDK 8。
public final class OperationLogAppendAdapter implements Runnable {
    private final Supplier<OperationLogDao> dao;
    private final OperationLogRecord record;

    public OperationLogAppendAdapter(Supplier<OperationLogDao> dao, OperationLogRecord record) {
        this.dao = dao;
        this.record = record;
    }

    @Override
    public void run() {
        dao.get().append(record);
    }
}
