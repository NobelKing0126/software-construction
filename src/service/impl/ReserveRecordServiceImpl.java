package service.impl;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.function.Function;
import java.util.function.Predicate;
import common.Result;
import common.annotation.OperationLog;
import common.exception.BusinessException;
import common.exception.DataAccessException;
import common.exception.InvalidReserveStatusException;
import common.exception.ParameterEmptyException;
import common.exception.PermissionDeniedException;
import common.exception.ResourceNotFoundException;
import common.exception.ResourceOccupiedException;
import dao.DaoFactory;
import dao.ReserveRecordDao;
import dao.ResourceDao;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;
import enums.ResourceStatus;
import enums.UserRole;
import service.ReserveRecordService;
import utils.TextUtil;
// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class ReserveRecordServiceImpl implements ReserveRecordService {
    private static final Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>>
            QUERY_STRATEGIES = queryStrategies();
    private static ReserveRecordServiceImpl instance;
    private final ReserveRecordDao records;
    private final ResourceDao resources;
    private ReserveRecordServiceImpl() {
        records = DaoFactory.getReserveRecordDao();
        resources = DaoFactory.getResourceDao();
    }
    public static synchronized ReserveRecordServiceImpl getInstance() {
        if (instance == null) instance = new ReserveRecordServiceImpl();
        return instance;
    }
    @Override
    public void requireStudentAccess(User user) { ensureStudent(user); }
    @Override
    public void requireAdminReserveAccess(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以审核或查询全部预约。",
                UserRole.ADMIN);
    }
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
    @Override
    public Result<List<ReserveRecord>> queryMyReserves(User user) {
        ensureStudent(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream()
                    .filter(record -> user.getUsername().equals(record.getApplicantUsername())),
                    "查询我的预约成功。", "当前没有预约记录。");
        }
    }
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
    @Override
    public Result<List<ReserveRecord>> queryAllReserves(User user) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream(),
                    "查询全部预约成功。", "当前没有预约记录。");
        }
    }
    @Override
    public Result<List<ReserveRecord>> queryPendingReserves(User user) {
        requireAdminReserveAccess(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return ServiceSupport.collectQuery(records.findAll().stream()
                    .filter(record -> record.getStatus() == ReserveStatus.PENDING),
                    "查询待审核预约成功。", "当前没有待审核预约。");
        }
    }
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
    private static Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>>
            queryStrategies() {
        Map<ReserveQueryField, Function<String, Predicate<ReserveRecord>>> strategies =
                new EnumMap<ReserveQueryField,
                        Function<String, Predicate<ReserveRecord>>>(ReserveQueryField.class);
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
    private static ReserveStatus parseStatus(String value) {
        try {
            return ReserveStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("预约状态无效，请输入 PENDING、PASS、REJECT 或 CANCEL。");
        }
    }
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
    private Map<ReserveStatus, Long> countByStatus(List<ReserveRecord> source) {
        return source.stream().collect(
                Collectors.groupingBy(ReserveRecord::getStatus, Collectors.counting()));
    }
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
    private void addAndSaveReserve(ReserveRecord record) {
        records.add(record);
        ServiceSupport.persistOrRollback(records::save, () -> records.remove(record));
    }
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
    private boolean hasPassConflict(String resourceId, LocalDateTime start, LocalDateTime end) {
        return records.findAll().stream().anyMatch(record -> resourceId.equals(record.getResourceId())
                && record.getStatus() == ReserveStatus.PASS
                && start.isBefore(record.getReserveEndTime())
                && record.getReserveStartTime().isBefore(end));
    }
    private String generateReserveId() {
        return TextUtil.uniqueUuid(id -> records.findById(id) != null);
    }
    private ReserveRecord requireRecord(String id, String message) {
        ReserveRecord record = records.findById(id);
        if (record == null) throw new BusinessException(message);
        return record;
    }
    private void requireTransition(ReserveStatus current, ReserveStatus next) {
        if (!current.canTransitionTo(next)) {
            if (next == ReserveStatus.CANCEL)
                throw new InvalidReserveStatusException("当前预约状态不可取消。");
            if (next == ReserveStatus.PASS || next == ReserveStatus.REJECT)
                throw new InvalidReserveStatusException("该预约已处理，不能重复审核。");
            throw new InvalidReserveStatusException("预约状态变更不合法。");
        }
    }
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
    private void ensureStudent(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅学生可以办理个人预约。", UserRole.STUDENT);
    }
    private void ensureAdmin(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以管理校园资源。", UserRole.ADMIN);
    }
}
