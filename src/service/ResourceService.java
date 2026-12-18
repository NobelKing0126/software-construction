package service;

import common.Result;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;

import java.util.List;

/**
 * 校园资源业务接口，提供资源管理、查询和权限校验操作。
 * <p>
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public interface ResourceService {
    /**
     * 校验用户是否具有资源管理权限。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    void requireAdminAccess(User user);

    /**
     * 新增一个状态为可预约的校园资源。
     *
     * @param user 当前管理员
     * @param name 资源名称，不能为空
     * @param type 资源类型
     * @param location 资源位置
     * @param description 资源说明
     * @return 包含新资源的成功结果，资源 ID 由系统生成
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ParameterEmptyException 资源名称为 {@code null} 或空字符串时抛出
     * @throws common.exception.DataAccessException 新资源保存失败时抛出，此时内存新增会回滚
     */
    Result<CampusResource> addResource(User user, String name, String type,
                                       String location, String description);

    /**
     * 查询全部校园资源，结果按资源 ID 升序排列。
     *
     * @param user 当前管理员
     * @return 包含全部资源的结果；没有资源时返回空列表和对应提示
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<List<CampusResource>> queryAllResources(User user);

    /**
     * 查询当前可预约的校园资源，结果按资源 ID 升序排列。
     *
     * @param user 当前学生
     * @return 仅包含 {@link ResourceStatus#AVAILABLE} 资源的结果；没有匹配时返回空列表
     * @throws common.exception.PermissionDeniedException 用户不是学生时抛出
     */
    Result<List<CampusResource>> queryAvailableResources(User user);

    /**
     * 按名称关键词查询校园资源，结果按资源 ID 升序排列。
     * <p>
     * 管理员可查看全部状态，学生只能查看可预约资源；名称匹配采用区分大小写的包含判断。
     *
     * @param user 当前管理员或学生
     * @param keyword 资源名称关键词，不能为空
     * @return 匹配资源的结果；没有匹配时返回空列表
     * @throws common.exception.PermissionDeniedException 用户角色不允许查询资源时抛出
     * @throws common.exception.ParameterEmptyException 关键词为 {@code null} 或空字符串时抛出
     */
    Result<List<CampusResource>> queryResourcesByName(User user, String keyword);

    /**
     * 按资源 ID 查询校园资源。
     * <p>
     * 管理员可查询任意状态资源，学生只能查询状态为可预约的资源。
     *
     * @param user 当前管理员或学生
     * @param id 资源 ID
     * @return 查询成功时返回资源；资源不存在或学生无权查看时返回失败结果
     * @throws common.exception.PermissionDeniedException 用户角色不允许查询资源时抛出
     */
    Result<CampusResource> queryResourceById(User user, String id);

    /**
     * 校验当前用户可修改指定资源。
     *
     * @param user 当前操作用户
     * @param id 待修改资源 ID
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ResourceNotFoundException 资源不存在时抛出
     */
    void requireResourceForModification(User user, String id);

    /**
     * 修改校园资源的名称、类型、位置和状态。
     * <p>
     * 存在已通过预约时，资源状态必须保持 {@link ResourceStatus#OCCUPIED}；
     * 保存失败时会恢复修改前的字段值。
     *
     * @param user 当前管理员
     * @param id 待修改资源 ID
     * @param name 新资源名称，不能为空
     * @param type 新资源类型
     * @param location 新资源位置
     * @param status 新资源状态，不能为 {@code null}
     * @return 包含修改后资源的成功结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ResourceNotFoundException 资源不存在时抛出
     * @throws common.exception.ParameterEmptyException 资源名称为 {@code null} 或空字符串时抛出
     * @throws common.exception.InvalidResourceStatusException 资源状态为 {@code null} 时抛出
     * @throws common.exception.BusinessException 存在已通过预约但试图将状态改为非占用时抛出
     * @throws common.exception.DataAccessException 保存失败时抛出，此时资源字段会恢复原值
     */
    Result<CampusResource> modifyResource(User user, String id, String name,
                                          String type, String location, ResourceStatus status);

    /**
     * 删除指定校园资源。
     * <p>
     * 存在已通过或待审核预约时禁止删除；删除操作先持久化成功，再从内存移除。
     *
     * @param user 当前管理员
     * @param id 待删除资源 ID
     * @return 删除成功的空数据结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ResourceNotFoundException 资源不存在时抛出
     * @throws common.exception.BusinessException 存在已通过或待审核预约时抛出
     * @throws common.exception.DataAccessException 删除结果保存失败时抛出
     */
    Result<Void> deleteResource(User user, String id);
}
