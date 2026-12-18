package dao;

import entity.ReserveRecord;

public interface ReserveRecordDao extends BaseDao<ReserveRecord> {
    // 未找到时返回 null。
    ReserveRecord findById(String id);

    boolean existsPassedByResourceId(String resourceId);
}
