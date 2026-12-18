package dao;

import entity.CampusResource;

/**
 * 校园资源数据访问接口。
 */
public interface ResourceDao extends BaseDao<CampusResource> {
    /**
     * 按资源 ID 查询资源。
     *
     * @param id 资源 ID
     * @return 匹配的资源；未找到时返回 {@code null}。返回对象仍与 DAO 共享
     */
    CampusResource findById(String id);

    /**
     * 持久化删除指定资源。
     * <p>
     * 仅当保存成功后才从内存集合删除该资源；保存失败时保留原列表及其顺序。
     *
     * @param resource 待删除的资源
     * @throws common.exception.DataAccessException 保存失败时抛出
     */
    void removeAndSave(CampusResource resource);
}
