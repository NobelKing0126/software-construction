package dao;

import entity.ReserveRecord;
import java.util.List;

public interface ReserveRecordDao extends BaseDao<ReserveRecord> {
    List<ReserveRecord> findAll();

    ReserveRecord findById(String id);

    void remove(ReserveRecord record);
}
