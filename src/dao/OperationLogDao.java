package dao;

import entity.OperationLogRecord;

import java.util.List;

/**
 * 操作日志数据访问接口，仅提供追加写入和查询操作。
 * <p>
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public interface OperationLogDao {
    /**
     * 追加一条操作日志。
     * <p>
     * 仅在持久化追加成功后同步到内存集合；记录无效、编号重复或存储不可用时抛出
     * {@link common.exception.DataAccessException}。
     *
     * @param record 待追加的操作日志记录
     * @throws common.exception.DataAccessException 记录无效、编号重复或追加失败时抛出
     */
    void append(OperationLogRecord record);

    /**
     * 返回当前操作日志内存集合的独立列表副本。
     *
     * @return 包含当前全部操作日志的新列表，其中记录对象仍与 DAO 共享
     * @throws common.exception.DataAccessException 日志存储处于不可用状态时抛出
     */
    List<OperationLogRecord> findAll();
}
