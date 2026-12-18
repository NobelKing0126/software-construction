package dao;

import entity.CampusResource;

public interface ResourceDao extends BaseDao<CampusResource> {
    // 未找到时返回 null。
    CampusResource findById(String id);

    // 保存成功后才从内存删除；失败保留原列表及其顺序。
    void removeAndSave(CampusResource resource);
}
