package dao;

import entity.OperationLogRecord;

import java.util.List;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public interface OperationLogDao {
    // 文件追加并关闭成功后才同步内存；存储不可用时抛出 DataAccessException。
    void append(OperationLogRecord record);

    // 返回独立列表，其中实体仍与 DAO 共享。
    List<OperationLogRecord> findAll();
}
