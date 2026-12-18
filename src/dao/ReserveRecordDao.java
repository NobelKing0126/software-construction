package dao;

import entity.ReserveRecord;

/**
 * 预约记录数据访问接口，不承载预约审批与状态迁移规则。
 */
public interface ReserveRecordDao extends BaseDao<ReserveRecord> {
    /**
     * 按预约记录 ID 查询预约记录。
     *
     * @param id 预约记录 ID
     * @return 匹配的预约记录；未找到时返回 {@code null}。返回对象仍与 DAO 共享
     */
    ReserveRecord findById(String id);

    /**
     * 判断指定资源是否存在状态为 {@link enums.ReserveStatus#PASS} 的预约记录。
     *
     * @param resourceId 资源 ID
     * @return 存在已通过预约时返回 {@code true}，否则返回 {@code false}
     */
    boolean existsPassedByResourceId(String resourceId);
}
