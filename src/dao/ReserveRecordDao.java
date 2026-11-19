package dao;

import entity.ReserveRecord;
import java.util.List;

public interface ReserveRecordDao extends BaseDao<ReserveRecord> {
    // 返回独立列表，其中实体仍与 DAO 共享。
    List<ReserveRecord> findAll();

    // 未找到时返回 null。
    ReserveRecord findById(String id);

    // 仅从内存删除，不自动保存。
    void remove(ReserveRecord record);

    boolean existsPassedByResourceId(String resourceId);
}
