package service.impl;

import common.Result;
import common.annotation.OperationLog;
import common.exception.*;
import dao.DaoFactory;
import dao.ReserveRecordDao;
import dao.ResourceDao;
import entity.*;
import enums.*;
import service.ReserveRecordService;
import utils.TextUtil;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 预约记录业务实现，协调预约记录 DAO 与资源 DAO 完成预约申请、审核、取消、查询和统计。
 * <p>
 * 复合业务在 {@link ServiceSupport#DOMAIN_LOCK} 保护下执行。状态迁移仅允许
 * {@code PENDING} 到 {@code PASS}/{@code REJECT}/{@code CANCEL}，以及 {@code PASS} 到 {@code CANCEL}；
 * 涉及预约与资源双份数据时，保存失败会恢复内存状态并补偿已写入的数据。
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public class ReserveRecordServiceImpl implements ReserveRecordService {
    /**
     * 预约查询字段到记录匹配条件工厂的映射。
     */
    private static final Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>>
            QUERY_STRATEGIES = queryStrategies();
    private static ReserveRecordServiceImpl instance;
    private final ReserveRecordDao records;
    private final ResourceDao resources;

    /**
     * 初始化单例并绑定预约记录 DAO 与资源 DAO。
     */
    private ReserveRecordServiceImpl() {
        records = DaoFactory.getReserveRecordDao();
        resources = DaoFactory.getResourceDao();
    }

    /**
     * 获取预约记录服务的线程安全懒加载单例。
     *
     * @return 全局共享的预约记录服务实例
     */
    public static synchronized ReserveRecordServiceImpl getInstance() {
        if (instance == null) instance = new ReserveRecordServiceImpl();
        return instance;
    }

    /**
     * 创建各查询字段对应的记录匹配条件工厂。
     *
     * @return 按查询字段索引的匹配条件映射
     */
    private static Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>>
    queryStrategies() {
        Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>> strategies =
                new EnumMap<>(ReserveQueryField.class);
        strategies.put(ReserveQueryField.RESOURCE_ID,
                value -> record -> value.equals(record.getResourceId()));
        strategies.put(ReserveQueryField.APPLICANT,
                value -> record -> value.equals(record.getApplicantUsername()));
        strategies.put(ReserveQueryField.STATUS, value -> {
            ReserveStatus status = parseStatus(value);
            return record -> status == record.getStatus();
        });
        return strategies;
    }

    /**
     * 将枚举常量名称解析为预约状态。
     *
     * @param value 预约状态名称
     * @return 对应的预约状态枚举值
     * @throws BusinessException 状态名称不是有效枚举常量时抛出
     */
    private static ReserveStatus parseStatus(String value) {
        try {
            return ReserveStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("预约状态无效，请输入 PENDING、PASS、REJECT 或 CANCEL。");
        }
    }

    /**
     * 校验当前用户为学生。
     *
     * @param user 当前操作用户
     * @throws PermissionDeniedException 用户不是学生时抛出
     */
    @Override
    public void requireStudentAccess(User user) {
        ensureStudent(user);
    }

    /**
     * 校验当前用户为管理员。
     *
     * @param user 当前操作用户
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public void requireAdminReserveAccess(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以审核或查询全部预约。",
                UserRole.ADMIN);
    }

    /**
     * 校验时间与资源可用性后，为学生创建待审核预约并持久化。
     * <p>
     * 预约区间采用左闭右开语义，与已通过预约端点相接时不算冲突；保存失败会从内存回滚新增记录。
     *
     * @param user 当前学生
     * @param resourceId 预约资源 ID
     * @param start 预约开始时间
     * @param end 预约结束时间
     * @param remark 预约备注
     * @return 包含新预约记录的成功结果
     * @throws PermissionDeniedException 用户不是学生时抛出
     * @throws ResourceNotFoundException 资源不存在时抛出
     * @throws ParameterEmptyException 开始或结束时间为 {@code null} 时抛出
     * @throws BusinessException 开始时间不早于结束时间，或结束时间早于当前时间时抛出
     * @throws ResourceOccupiedException 与已通过预约时间冲突，或资源当前不可预约时抛出
     * @throws DataAccessException 保存失败时抛出，此时新增记录会回滚
     */
    @Override
    @OperationLog("提交预约申请")
    public Result<ReserveRecord> submitReserve(User user, String resourceId,
                                               LocalDateTime start, LocalDateTime end, String remark) {
        ensureStudent(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            validateSubmission(resourceId, start, end);
            String recordId = generateReserveId();
            ReserveRecord record = new ReserveRecord(recordId, resourceId, user.getUsername(),
                    LocalDateTime.now(), start, end, ReserveStatus.PENDING, remark);
            addAndSaveReserve(record);
            return Result.success("预约申请提交成功，记录 ID：" + recordId, record);
        }
    }

    /**
     * 查询当前学生本人的全部预约记录。
     *
     * @param user 当前学生
     * @return 本人预约记录列表结果
     * @throws PermissionDeniedException 用户不是学生时抛出
     */
    @Override
    public Result<List<ReserveRecord>> queryMyReserves(User user) {
        ensureStudent(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream()
                            .filter(record -> user.getUsername().equals(record.getApplicantUsername())),
                    "查询我的预约成功。", "当前没有预约记录。");
        }
    }

    /**
     * 取消当前学生本人的待审核或已通过预约。
     * <p>
     * 取消已通过预约时，若该资源没有其他已通过预约，则将资源状态恢复为可预约；
     * 取消不会清空之前保存的审核信息。保存失败时会恢复预约和资源相关字段。
     *
     * @param user 当前学生
     * @param recordId 待取消的预约记录 ID
     * @return 包含取消后预约记录的成功结果
     * @throws PermissionDeniedException 用户不是学生或预约不属于本人时抛出
     * @throws BusinessException 预约记录不存在时抛出
     * @throws InvalidReserveStatusException 当前预约状态不可取消时抛出
     * @throws ResourceNotFoundException 取消已通过预约时关联资源不存在
     * @throws DataAccessException 预约或资源保存失败时抛出；若补偿也失败则抛出组合异常
     */
    @Override
    @OperationLog("取消预约")
    public Result<ReserveRecord> cancelReserve(User user, String recordId) {
        ensureStudent(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            ReserveRecord record = requireRecord(recordId, "预约记录不存在，无法取消。");
            if (!user.getUsername().equals(record.getApplicantUsername())) {
                throw new PermissionDeniedException("只能取消本人的预约。");
            }
            requireTransition(record.getStatus(), ReserveStatus.CANCEL);
            CampusResource resource = findResourceToRelease(record);
            updateReserveStatus(record, ReserveStatus.CANCEL, resource, ResourceStatus.AVAILABLE, null);
            return Result.success("预约取消成功。", record);
        }
    }

    /**
     * 查询全部预约记录。
     *
     * @param user 当前管理员
     * @return 全部预约记录列表结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<List<ReserveRecord>> queryAllReserves(User user) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream(),
                    "查询全部预约成功。", "当前没有预约记录。");
        }
    }

    /**
     * 查询状态为待审核的预约记录。
     *
     * @param user 当前管理员
     * @return 待审核预约记录列表结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<List<ReserveRecord>> queryPendingReserves(User user) {
        requireAdminReserveAccess(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream()
                            .filter(record -> record.getStatus() == ReserveStatus.PENDING),
                    "查询待审核预约成功。", "当前没有待审核预约。");
        }
    }

    /**
     * 审核待处理的预约申请。
     * <p>
     * 驳回时要求原因非空，仅更新预约记录；通过时检查资源存在、时间不冲突且资源可占用，
     * 同时将资源状态更新为占用。保存失败时会恢复预约与资源状态并尝试补偿已保存的数据。
     *
     * @param user 当前管理员
     * @param recordId 待审核预约记录 ID
     * @param decision 审核决定
     * @param rejectReason 驳回原因，驳回时不能为空白
     * @return 包含审核后预约记录的成功结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     * @throws BusinessException 预约记录不存在或审核决定为空时抛出
     * @throws InvalidReserveStatusException 当前预约状态不允许本次审核时抛出
     * @throws ParameterEmptyException 驳回原因为空白时抛出
     * @throws ResourceNotFoundException 审核通过时关联资源不存在
     * @throws ResourceOccupiedException 审核通过时预约时间冲突或资源不可占用
     * @throws DataAccessException 预约或资源保存失败时抛出；若补偿也失败则抛出组合异常
     */
    @Override
    @OperationLog("审核预约")
    public Result<ReserveRecord> auditReserve(User user, String recordId, AuditDecision decision,
                                              String rejectReason) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            ReserveRecord record = requireRecord(recordId, "预约记录不存在，无法审核。");
            if (decision == null) throw new BusinessException("审核决定不能为空。");
            ReserveStatus nextStatus =
                    decision == AuditDecision.REJECT ? ReserveStatus.REJECT : ReserveStatus.PASS;
            requireTransition(record.getStatus(), nextStatus);
            if (decision == AuditDecision.REJECT) {
                if (TextUtil.isBlank(rejectReason)) {
                    throw new ParameterEmptyException("驳回原因不能为空。");
                }
                updateReserveStatus(record, ReserveStatus.REJECT, null, null, rejectReason);
                return Result.success("预约审核驳回。", record);
            }
            CampusResource resource = requireApprovableResource(record);
            updateReserveStatus(record, ReserveStatus.PASS, resource, ResourceStatus.OCCUPIED, "");
            return Result.success("预约审核通过。", record);
        }
    }

    /**
     * 按资源 ID、申请人或预约状态精确查询预约记录。
     *
     * @param user 当前管理员
     * @param field 查询字段
     * @param value 查询值；按状态查询时必须为有效枚举常量名称
     * @return 匹配预约记录列表结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     * @throws ParameterEmptyException 查询值为 {@code null} 或空字符串时抛出
     * @throws BusinessException 查询字段为空、不支持或状态值无效时抛出
     */
    @Override
    public Result<List<ReserveRecord>> queryReserves(User user, ReserveQueryField field, String value) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            if (value == null || value.isEmpty()) {
                throw new ParameterEmptyException("预约查询值不能为空。");
            }
            if (field == null) {
                throw new BusinessException("预约查询条件不能为空。");
            }
            Function<String, Predicate<ReserveRecord>> strategy = QUERY_STRATEGIES.get(field);
            if (strategy == null) {
                throw new BusinessException("预约查询条件无效。");
            }
            return ServiceSupport.collectQuery(
                    records.findAll().stream().filter(strategy.apply(value)),
                    "预约查询成功。", "未找到匹配的预约记录。");
        }
    }

    /**
     * 构建各资源的预约申请、审核结果及通过率统计。
     *
     * @param user 当前管理员
     * @return 按资源 ID 升序排列的统计结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<List<ResourceStatDTO>> queryResourceStats(User user) {
        requireAdminReserveAccess(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            List<ResourceStatDTO> statistics = buildResourceStats().stream()
                    .sorted(Comparator.comparing(ResourceStatDTO::getResourceId))
                    .collect(Collectors.toList());
            return Result.success(statistics.isEmpty() ? "当前没有预约记录。" : "资源使用统计成功。", statistics);
        }
    }

    /**
     * 按通过次数降序、资源 ID 升序查询热门资源排行。
     *
     * @param user 当前管理员
     * @param topN 最多返回的统计条数，必须大于 {@code 0}
     * @return 截取后的热门资源统计结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     * @throws BusinessException {@code topN} 不是正整数时抛出
     */
    @Override
    public Result<List<ResourceStatDTO>> queryHotResources(User user, int topN) {
        requireAdminReserveAccess(user);
        if (topN <= 0) {
            throw new BusinessException("TopN 必须为正整数。");
        }
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            List<ResourceStatDTO> statistics = buildResourceStats().stream()
                    .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed()
                            .thenComparing(ResourceStatDTO::getResourceId))
                    .limit(topN)
                    .collect(Collectors.toList());
            return Result.success(statistics.isEmpty() ? "当前没有预约记录。" : "热门资源排行查询成功。", statistics);
        }
    }

    /**
     * 按申请人统计预约总数、通过数和驳回数。
     *
     * @param user 当前管理员
     * @return 按申请人用户名升序排列的统计结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<List<UserReserveStatDTO>> queryUserStats(User user) {
        requireAdminReserveAccess(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            Map<String, List<ReserveRecord>> grouped = records.findAll().stream()
                    .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername));
            List<UserReserveStatDTO> statistics = grouped.entrySet().stream()
                    .map(entry -> {
                        Map<ReserveStatus, Long> counts = countByStatus(entry.getValue());
                        UserReserveStatDTO dto = new UserReserveStatDTO();
                        dto.setApplicantUsername(entry.getKey());
                        dto.setTotalApplyCount(entry.getValue().size());
                        dto.setPassCount(counts.getOrDefault(ReserveStatus.PASS, 0L));
                        dto.setRejectCount(counts.getOrDefault(ReserveStatus.REJECT, 0L));
                        return dto;
                    })
                    .sorted(Comparator.comparing(UserReserveStatDTO::getApplicantUsername))
                    .collect(Collectors.toList());
            return Result.success(statistics.isEmpty() ? "当前没有预约记录。" : "用户预约统计成功。", statistics);
        }
    }

    /**
     * 汇总全部预约状态的数量，无记录的状态计为 {@code 0}。
     *
     * @param user 当前管理员
     * @return 按枚举声明顺序包含全部状态的汇总结果
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<Map<ReserveStatus, Long>> queryStatusSummary(User user) {
        requireAdminReserveAccess(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            Map<ReserveStatus, Long> counts = countByStatus(records.findAll());
            Map<ReserveStatus, Long> summary = Arrays.stream(ReserveStatus.values())
                    .collect(Collectors.toMap(status -> status,
                            status -> counts.getOrDefault(status, 0L),
                            (left, right) -> left, LinkedHashMap::new));
            return Result.success("预约状态汇总成功。", summary);
        }
    }

    /**
     * 按资源 ID 汇总预约记录并构建资源统计对象。
     * <p>
     * 关联资源已被删除时，资源名称使用“资源已删除”；通过率为通过数量除以申请总数。
     *
     * @return 未排序的资源统计列表
     */
    private List<ResourceStatDTO> buildResourceStats() {
        Map<String, List<ReserveRecord>> grouped = records.findAll().stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId));
        Map<String, String> resourceNames = resources.findAll().stream()
                .collect(Collectors.toMap(CampusResource::getId, CampusResource::getName,
                        (first, second) -> first));
        return grouped.entrySet().stream()
                .map(entry -> {
                    Map<ReserveStatus, Long> counts = countByStatus(entry.getValue());
                    long total = entry.getValue().size();
                    long passed = counts.getOrDefault(ReserveStatus.PASS, 0L);
                    ResourceStatDTO dto = new ResourceStatDTO();
                    dto.setResourceId(entry.getKey());
                    dto.setResourceName(resourceNames.getOrDefault(entry.getKey(), "资源已删除"));
                    dto.setTotalApplyCount(total);
                    dto.setPassCount(passed);
                    dto.setRejectCount(counts.getOrDefault(ReserveStatus.REJECT, 0L));
                    dto.setCancelCount(counts.getOrDefault(ReserveStatus.CANCEL, 0L));
                    dto.setPassRate(total == 0 ? 0.0 : (double) passed / total);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * 按预约状态统计记录数量。
     *
     * @param source 待统计的预约记录列表
     * @return 状态到记录数量的映射；没有记录的状态不会出现在映射中
     */
    private Map<ReserveStatus, Long> countByStatus(List<ReserveRecord> source) {
        return source.stream().collect(
                Collectors.groupingBy(ReserveRecord::getStatus, Collectors.counting()));
    }

    /**
     * 校验预约提交涉及资源、时间区间和资源状态。
     *
     * @param resourceId 预约资源 ID
     * @param start 预约开始时间
     * @param end 预约结束时间
     * @throws ResourceNotFoundException 资源不存在时抛出
     * @throws ParameterEmptyException 开始或结束时间为 {@code null} 时抛出
     * @throws BusinessException 时间顺序无效或结束时间早于当前时间时抛出
     * @throws ResourceOccupiedException 与已通过预约时间冲突或资源不可预约时抛出
     */
    private void validateSubmission(String resourceId, LocalDateTime start, LocalDateTime end) {
        CampusResource resource = resources.findById(resourceId);
        if (resource == null) throw new ResourceNotFoundException("资源不存在，无法提交预约。");
        if (start == null || end == null)
            throw new ParameterEmptyException("预约开始时间和结束时间不能为空。");
        if (!start.isBefore(end)) throw new BusinessException("开始时间必须早于结束时间。");
        if (end.isBefore(LocalDateTime.now()))
            throw new BusinessException("结束时间不能早于当前时间。");
        if (hasPassConflict(resourceId, start, end))
            throw new ResourceOccupiedException("预约时间冲突：该资源已有已通过的预约。");
        if (resource.getStatus() != ResourceStatus.AVAILABLE)
            throw new ResourceOccupiedException("资源当前不可预约。");
    }

    /**
     * 将新增预约加入内存并持久化，保存失败时从内存移除。
     *
     * @param record 新增预约记录
     * @throws DataAccessException 保存失败时抛出，此时内存新增会回滚
     */
    private void addAndSaveReserve(ReserveRecord record) {
        records.add(record);
        ServiceSupport.persistOrRollback(records::save, () -> records.remove(record));
    }

    /**
     * 查找预约关联资源并校验其是否允许审核通过。
     *
     * @param record 待审核的预约记录
     * @return 可用于更新为占用状态的资源
     * @throws ResourceNotFoundException 关联资源不存在时抛出
     * @throws ResourceOccupiedException 时间冲突，或资源状态不允许审核通过时抛出
     */
    private CampusResource requireApprovableResource(ReserveRecord record) {
        CampusResource resource = resources.findById(record.getResourceId());
        if (resource == null) {
            throw new ResourceNotFoundException("关联资源不存在，无法审核通过。");
        }
        if (hasPassConflict(record.getResourceId(),
                record.getReserveStartTime(), record.getReserveEndTime())) {
            throw new ResourceOccupiedException("预约时间冲突：该资源已有已通过的预约。");
        }
        boolean otherPass = records.existsPassedByResourceId(record.getResourceId());
        if (resource.getStatus() != ResourceStatus.AVAILABLE
                && !(otherPass && resource.getStatus() == ResourceStatus.OCCUPIED)) {
            throw new ResourceOccupiedException("资源当前不可审核通过。");
        }
        return resource;
    }

    /**
     * 查找取消已通过预约后需要释放的资源。
     * <p>
     * 非已通过状态（如待审核）不占用资源，直接返回 {@code null}；
     * 已通过预约仅在不存在其他同资源已通过记录时返回资源。
     *
     * @param record 待取消的预约记录
     * @return 需要恢复为可预约状态的资源；无需释放资源时返回 {@code null}
     * @throws ResourceNotFoundException 取消已通过预约但关联资源不存在时抛出
     */
    private CampusResource findResourceToRelease(ReserveRecord record) {
        if (record.getStatus() != ReserveStatus.PASS) {
            return null;
        }
        CampusResource resource = resources.findById(record.getResourceId());
        if (resource == null) {
            throw new ResourceNotFoundException("关联资源不存在，无法取消已通过预约。");
        }
        boolean otherPass = records.findAll().stream().anyMatch(other -> other != record
                && record.getResourceId().equals(other.getResourceId())
                && other.getStatus() == ReserveStatus.PASS);
        return otherPass ? null : resource;
    }

    /**
     * 判断目标区间是否与指定资源的已通过预约时间冲突。
     * <p>
     * 使用左闭右开区间重叠判断，首尾刚好相接的两个区间不视为冲突。
     *
     * @param resourceId 资源 ID
     * @param start 目标开始时间
     * @param end 目标结束时间
     * @return 存在时间重叠的已通过预约时返回 {@code true}
     */
    private boolean hasPassConflict(String resourceId, LocalDateTime start, LocalDateTime end) {
        return records.findAll().stream().anyMatch(record -> resourceId.equals(record.getResourceId())
                && record.getStatus() == ReserveStatus.PASS
                && start.isBefore(record.getReserveEndTime())
                && record.getReserveStartTime().isBefore(end));
    }

    /**
     * 生成当前预约集合中未使用的记录 ID。
     *
     * @return 新的 UUID 预约记录 ID
     */
    private String generateReserveId() {
        return TextUtil.uniqueUuid(id -> records.findById(id) != null);
    }

    /**
     * 按 ID 查找预约记录，不存在时抛出异常。
     *
     * @param id 预约记录 ID
     * @param message 记录不存在时的异常提示
     * @return 匹配的共享预约记录
     * @throws BusinessException 预约记录不存在时抛出
     */
    private ReserveRecord requireRecord(String id, String message) {
        ReserveRecord record = records.findById(id);
        if (record == null) throw new BusinessException(message);
        return record;
    }

    /**
     * 校验预约状态迁移是否合法。
     *
     * @param current 当前状态
     * @param next 目标状态
     * @throws InvalidReserveStatusException 状态迁移不合法时抛出
     */
    private void requireTransition(ReserveStatus current, ReserveStatus next) {
        if (!current.canTransitionTo(next)) {
            if (next == ReserveStatus.CANCEL)
                throw new InvalidReserveStatusException("当前预约状态不可取消。");
            if (next == ReserveStatus.PASS || next == ReserveStatus.REJECT)
                throw new InvalidReserveStatusException("该预约已处理，不能重复审核。");
            throw new InvalidReserveStatusException("预约状态变更不合法。");
        }
    }

    /**
     * 更新预约状态及可选的关联资源状态，并依次持久化。
     * <p>
     * 审核为通过或驳回时写入审核时间和原因；取消时保留已有审核信息。
     * 若任一保存失败，会恢复内存中的预约状态、审核信息和资源状态；若预约已写入存储，
     * 还会尝试保存恢复后的预约记录，补偿也失败时抛出组合异常。
     *
     * @param record 待更新的预约记录
     * @param nextStatus 新的预约状态
     * @param resource 需要同步更新状态的关联资源；无需更新时为 {@code null}
     * @param nextResourceStatus 新的资源状态；{@code resource} 非空时使用
     * @param rejectReason 审核驳回原因；通过时置为空字符串，取消时忽略
     * @throws DataAccessException 预约或资源保存失败时抛出；若补偿也失败则抛出组合异常
     */
    private void updateReserveStatus(ReserveRecord record, ReserveStatus nextStatus,
                                     CampusResource resource, ResourceStatus nextResourceStatus, String rejectReason) {
        ReserveStatus oldStatus = record.getStatus();
        String oldRejectReason = record.getRejectReason();
        LocalDateTime oldAuditTime = record.getAuditTime();
        ResourceStatus oldResourceStatus = resource == null ? null : resource.getStatus();
        record.setStatus(nextStatus);
        // 取消仅改变状态，保留已有审核信息；审核失败时三个字段一起恢复。
        if (nextStatus == ReserveStatus.PASS || nextStatus == ReserveStatus.REJECT) {
            record.setRejectReason(rejectReason);
            record.setAuditTime(LocalDateTime.now());
        }
        if (resource != null) resource.setStatus(nextResourceStatus);
        boolean reserveSaved = false;
        try {
            records.save();
            reserveSaved = true;
            if (resource != null) resources.save();
        } catch (DataAccessException e) {
            record.setStatus(oldStatus);
            record.setRejectReason(oldRejectReason);
            record.setAuditTime(oldAuditTime);
            if (resource != null) resource.setStatus(oldResourceStatus);
            if (reserveSaved) {
                try {
                    records.save();
                } catch (DataAccessException rollbackError) {
                    DataAccessException failure = new DataAccessException(
                            "数据保存失败且预约状态恢复失败，请联系管理员检查数据。", e);
                    failure.addSuppressed(rollbackError);
                    throw failure;
                }
            }
            throw e;
        }
    }

    /**
     * 校验当前用户为学生。
     *
     * @param user 当前操作用户
     * @throws PermissionDeniedException 用户不是学生时抛出
     */
    private void ensureStudent(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅学生可以办理个人预约。", UserRole.STUDENT);
    }

    /**
     * 校验当前用户为管理员。
     *
     * @param user 当前操作用户
     * @throws PermissionDeniedException 用户不是管理员时抛出
     */
    private void ensureAdmin(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以管理校园资源。", UserRole.ADMIN);
    }
}
