package service;

import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import entity.UserReserveStatDTO;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 预约记录业务接口，提供预约提交、取消、审核、查询和统计操作。
 * <p>
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public interface ReserveRecordService {
    /**
     * 校验用户是否具有办理个人预约的学生权限。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户不是学生时抛出
     */
    void requireStudentAccess(User user);

    /**
     * 校验用户是否具有审核或查询全部预约的管理员权限。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    void requireAdminReserveAccess(User user);

    /**
     * 为当前学生提交一条待审核的资源预约申请。
     *
     * @param user 当前学生
     * @param resourceId 预约资源 ID
     * @param start 预约开始时间，不能为 {@code null}
     * @param end 预约结束时间，不能为 {@code null}
     * @param remark 预约备注
     * @return 包含新提交预约记录的成功结果，记录 ID 由系统生成
     * @throws common.exception.PermissionDeniedException 用户不是学生时抛出
     * @throws common.exception.ResourceNotFoundException 资源不存在时抛出
     * @throws common.exception.ParameterEmptyException 开始或结束时间为 {@code null} 时抛出
     * @throws common.exception.BusinessException 开始时间不早于结束时间，或结束时间早于当前时间时抛出
     * @throws common.exception.ResourceOccupiedException 与已通过预约时间冲突，或资源当前不可预约时抛出
     * @throws common.exception.DataAccessException 预约保存失败时抛出，此时内存新增会回滚
     */
    Result<ReserveRecord> submitReserve(User user, String resourceId,
                                        LocalDateTime start, LocalDateTime end, String remark);

    /**
     * 查询当前学生本人的全部预约记录。
     *
     * @param user 当前学生
     * @return 本人预约记录的结果；没有记录时返回空列表和对应提示
     * @throws common.exception.PermissionDeniedException 用户不是学生时抛出
     */
    Result<List<ReserveRecord>> queryMyReserves(User user);

    /**
     * 取消当前学生本人的预约记录。
     * <p>
     * 只有待审核或已通过的预约可以取消；取消已通过预约时，若该资源没有其他已通过预约，
     * 则把资源恢复为可预约。取消会保留已有的审核信息。
     *
     * @param user 当前学生
     * @param recordId 待取消的预约记录 ID
     * @return 包含取消后预约记录的成功结果
     * @throws common.exception.PermissionDeniedException 用户不是学生或预约不属于本人时抛出
     * @throws common.exception.BusinessException 预约记录不存在时抛出
     * @throws common.exception.InvalidReserveStatusException 当前预约状态不可取消时抛出
     * @throws common.exception.ResourceNotFoundException 取消已通过预约时关联资源不存在
     * @throws common.exception.DataAccessException 预约或资源保存失败时抛出；若补偿也失败则抛出组合异常
     */
    Result<ReserveRecord> cancelReserve(User user, String recordId);

    /**
     * 查询全部学生的预约记录。
     *
     * @param user 当前管理员
     * @return 全部预约记录；没有记录时返回空列表和对应提示
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<List<ReserveRecord>> queryAllReserves(User user);

    /**
     * 查询所有待审核的预约记录。
     *
     * @param user 当前管理员
     * @return 状态为 {@link ReserveStatus#PENDING} 的预约记录；没有记录时返回空列表
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<List<ReserveRecord>> queryPendingReserves(User user);

    /**
     * 审核指定的待处理预约。
     * <p>
     * 通过时要求关联资源存在、预约时间不与已通过预约冲突，并将资源设为占用；
     * 驳回时必须提供非空驳回原因。保存失败时会恢复预约和资源的状态相关字段。
     *
     * @param user 当前管理员
     * @param recordId 待审核预约记录 ID
     * @param decision 审核决定
     * @param rejectReason 驳回原因；仅驳回时要求非空
     * @return 包含审核后预约记录的成功结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.BusinessException 预约记录不存在或审核决定为空时抛出
     * @throws common.exception.InvalidReserveStatusException 预约当前状态不可审核时抛出
     * @throws common.exception.ParameterEmptyException 驳回原因为空白时抛出
     * @throws common.exception.ResourceNotFoundException 审核通过时关联资源不存在
     * @throws common.exception.ResourceOccupiedException 审核通过时预约时间冲突或资源不可用
     * @throws common.exception.DataAccessException 预约或资源保存失败时抛出；若补偿也失败则抛出组合异常
     */
    Result<ReserveRecord> auditReserve(User user, String recordId, AuditDecision decision,
                                       String rejectReason);

    /**
     * 按指定字段精确查询预约记录。
     *
     * @param user 当前管理员
     * @param field 查询字段，支持资源 ID、申请人和预约状态
     * @param value 查询值；按状态查询时需为枚举常量名称
     * @return 匹配预约记录的结果；没有匹配时返回空列表
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.ParameterEmptyException 查询值为 {@code null} 或空字符串时抛出
     * @throws common.exception.BusinessException 查询字段为空、不支持或状态值无效时抛出
     */
    Result<List<ReserveRecord>> queryReserves(User user, ReserveQueryField field, String value);

    /**
     * 统计各资源的预约申请数量、通过/驳回/取消数量及通过率。
     *
     * @param user 当前管理员
     * @return 按资源 ID 升序排列的资源统计结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<List<ResourceStatDTO>> queryResourceStats(User user);

    /**
     * 按通过次数查询热门资源排行。
     *
     * @param user 当前管理员
     * @param TopN 最多返回的资源数量，必须为正整数
     * @return 按通过次数降序、资源 ID 升序排列的统计结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws common.exception.BusinessException {@code TopN} 不是正整数时抛出
     */
    Result<List<ResourceStatDTO>> queryHotResources(User user, int TopN);

    /**
     * 按申请人统计预约总数、通过数和驳回数。
     *
     * @param user 当前管理员
     * @return 按申请人用户名升序排列的用户统计结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<List<UserReserveStatDTO>> queryUserStats(User user);

    /**
     * 汇总各预约状态对应的记录数量。
     *
     * @param user 当前管理员
     * @return 包含全部预约状态及其数量的映射，无记录的状态数量为 {@code 0}
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    Result<Map<ReserveStatus, Long>> queryStatusSummary(User user);
}
