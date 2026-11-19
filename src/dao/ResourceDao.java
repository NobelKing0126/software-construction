package dao;

import entity.CampusResource;
import java.util.List;

public interface ResourceDao extends BaseDao<CampusResource> {
    // 返回独立列表，其中实体仍与 DAO 共享。
    List<CampusResource> findAll();

    // 未找到时返回 null。
    CampusResource findById(String id);

    // 仅从内存删除，不自动保存。
    void remove(CampusResource resource);

    // 保存成功后才从内存删除；失败保留原列表及其顺序。
    void removeAndSave(CampusResource resource);
}
