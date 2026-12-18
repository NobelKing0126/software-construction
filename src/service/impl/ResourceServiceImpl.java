package service.impl;

import common.Result;
import common.annotation.OperationLog;
import common.exception.BusinessException;
import common.exception.InvalidResourceStatusException;
import common.exception.ParameterEmptyException;
import common.exception.ResourceNotFoundException;
import dao.DaoFactory;
import dao.ReserveRecordDao;
import dao.ResourceDao;
import entity.CampusResource;
import entity.User;
import enums.ReserveStatus;
import enums.ResourceStatus;
import enums.UserRole;
import service.ResourceService;
import utils.TextUtil;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 校园资源业务实现，协调资源 DAO 与预约记录 DAO 完成资源管理。
 * <p>
 * 资源新增、修改、删除和查询在 {@link ServiceSupport#DOMAIN_LOCK} 保护下执行；
 * 持久化失败时会配合内存补偿恢复修改前状态。
 */
public class ResourceServiceImpl implements ResourceService {
    private static ResourceServiceImpl instance;
    private final ResourceDao resources;
    private final ReserveRecordDao records;

    /**
     * 初始化单例并绑定资源 DAO 与预约记录 DAO。
     */
    private ResourceServiceImpl() {
        resources = DaoFactory.getResourceDao();
        records = DaoFactory.getReserveRecordDao();
    }

    /**
     * 获取校园资源服务的线程安全懒加载单例。
     *
     * @return 全局共享的校园资源服务实例
     */
    public static synchronized ResourceServiceImpl getInstance() {
        if (instance == null) instance = new ResourceServiceImpl();
        return instance;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void requireAdminAccess(User user) {
        ensureAdmin(user);
    }

    /**
     * 生成资源 ID 并新增可预约资源，保存失败时从内存回滚。
     *
     * @param user 当前管理员
     * @param name 资源名称，不能为 {@code null} 或空字符串
     * @param type 资源类型
     * @param location 资源位置
     * @param description 资源说明
     * @return 包含新资源的成功结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws ParameterEmptyException 资源名称为空时抛出
     * @throws common.exception.DataAccessException 保存失败时抛出
     */
    @Override
    @OperationLog("新增校园资源")
    public Result<CampusResource> addResource(User user, String name, String type,
                                              String location, String description) {
        ensureAdmin(user);
        if (name == null || name.isEmpty())
            throw new ParameterEmptyException("资源名称不能为空。");
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            String id = generateResourceId();
            CampusResource resource = new CampusResource(id, name, type, ResourceStatus.AVAILABLE, location,
                    description);
            resources.add(resource);
            ServiceSupport.persistOrRollback(resources::save, () -> resources.remove(resource));
            return Result.success("资源新增成功，资源 ID：" + id, resource);
        }
    }

    /**
     * 查询全部资源并按资源 ID 升序排列。
     *
     * @param user 当前管理员
     * @return 资源列表结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    @Override
    public Result<List<CampusResource>> queryAllResources(User user) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return collectResourceQuery(resources.findAll().stream(),
                    "查询全部资源成功。", "当前没有校园资源。");
        }
    }

    /**
     * 查询状态为可预约的资源并按资源 ID 升序排列。
     *
     * @param user 当前学生
     * @return 可预约资源列表结果
     * @throws common.exception.PermissionDeniedException 用户不是学生时抛出
     */
    @Override
    public Result<List<CampusResource>> queryAvailableResources(User user) {
        ServiceSupport.requireRole(user, "只有学生可以查询可预约资源。", UserRole.STUDENT);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return collectResourceQuery(resources.findAll().stream()
                            .filter(resource -> resource.getStatus() == ResourceStatus.AVAILABLE),
                    "查询可预约资源成功。", "当前没有可预约资源。");
        }
    }

    /**
     * 按名称包含关系查询资源并按资源 ID 升序排列。
     * <p>
     * 管理员可查看全部状态，学生只能查看可预约状态；关键词匹配区分大小写。
     *
     * @param user 当前管理员或学生
     * @param keyword 资源名称关键词，不能为 {@code null} 或空字符串
     * @return 匹配资源列表结果
     * @throws common.exception.PermissionDeniedException 用户角色不允许查询资源时抛出
     * @throws ParameterEmptyException 关键词为空时抛出
     */
    @Override
    public Result<List<CampusResource>> queryResourcesByName(User user, String keyword) {
        ServiceSupport.requireRole(user, "当前账号角色无资源操作权限。",
                UserRole.ADMIN, UserRole.STUDENT);
        boolean admin = user.getRole() == UserRole.ADMIN;
        if (keyword == null || keyword.isEmpty()) {
            throw new ParameterEmptyException("资源名称关键词不能为空。");
        }
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return collectResourceQuery(resources.findAll().stream()
                            .filter(resource -> admin || resource.getStatus() == ResourceStatus.AVAILABLE)
                            .filter(resource -> resource.getName().contains(keyword)),
                    "按名称查询资源成功。", "未找到匹配的资源。");
        }
    }

    /**
     * 按资源 ID 查询资源，学生仅能查询可预约状态的资源。
     *
     * @param user 当前管理员或学生
     * @param id 资源 ID
     * @return 查询成功时返回资源；资源不存在或对学生不可见时返回失败结果
     * @throws common.exception.PermissionDeniedException 用户角色不允许查询资源时抛出
     */
    @Override
    public Result<CampusResource> queryResourceById(User user, String id) {
        ServiceSupport.requireRole(user, "当前账号角色无资源操作权限。",
                UserRole.ADMIN, UserRole.STUDENT);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            CampusResource resource = resources.findById(id);
            if (resource == null || user.getRole() == UserRole.STUDENT
                    && resource.getStatus() != ResourceStatus.AVAILABLE) {
                return Result.fail("未找到该 ID 对应的资源。");
            }
            return Result.success("查询资源成功。", resource);
        }
    }

    /**
     * 校验当前用户为管理员且指定资源存在。
     *
     * @param user 当前操作用户
     * @param id 资源 ID
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws ResourceNotFoundException 资源不存在时抛出
     */
    @Override
    public void requireResourceForModification(User user, String id) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            requireResource(id, "资源不存在，无法修改。");
        }
    }

    /**
     * 修改资源名称、类型、位置和状态；保存失败时恢复这四个字段。
     * <p>
     * 存在已通过预约时，资源状态必须为 {@link ResourceStatus#OCCUPIED}；资源说明不在此操作中修改。
     *
     * @param user 当前管理员
     * @param id 资源 ID
     * @param name 新资源名称，不能为 {@code null} 或空字符串
     * @param type 新资源类型
     * @param location 新资源位置
     * @param status 新资源状态，不能为 {@code null}
     * @return 包含修改后资源的成功结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws ResourceNotFoundException 资源不存在时抛出
     * @throws ParameterEmptyException 资源名称为空时抛出
     * @throws InvalidResourceStatusException 资源状态为 {@code null} 时抛出
     * @throws BusinessException 存在已通过预约但将状态改为非占用时抛出
     * @throws common.exception.DataAccessException 保存失败时抛出，此时资源字段会恢复
     */
    @Override
    @OperationLog("修改校园资源")
    public Result<CampusResource> modifyResource(User user, String id, String name,
                                                 String type, String location, ResourceStatus status) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            CampusResource resource = requireResource(id, "资源不存在，无法修改。");
            if (name == null || name.isEmpty())
                throw new ParameterEmptyException("资源名称不能为空。");
            if (status == null)
                throw new InvalidResourceStatusException("资源状态不能为空。");
            if (status != ResourceStatus.OCCUPIED && records.existsPassedByResourceId(id))
                throw new BusinessException("资源存在已通过预约，状态必须保持 OCCUPIED。");
            String oldName = resource.getName();
            String oldType = resource.getType();
            String oldLocation = resource.getLocation();
            ResourceStatus oldStatus = resource.getStatus();
            resource.setName(name);
            resource.setType(type);
            resource.setLocation(location);
            resource.setStatus(status);
            ServiceSupport.persistOrRollback(resources::save, () -> {
                resource.setName(oldName);
                resource.setType(oldType);
                resource.setLocation(oldLocation);
                resource.setStatus(oldStatus);
            });
            return Result.success("资源修改成功。", resource);
        }
    }

    /**
     * 删除无已通过或待审核预约的资源。
     *
     * @param user 当前管理员
     * @param id 资源 ID
     * @return 删除成功的空数据结果
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     * @throws ResourceNotFoundException 资源不存在时抛出
     * @throws BusinessException 存在已通过或待审核预约时抛出
     * @throws common.exception.DataAccessException 删除持久化失败时抛出
     */
    @Override
    @OperationLog("删除校园资源")
    public Result<Void> deleteResource(User user, String id) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            CampusResource resource = requireResource(id, "资源不存在，无法删除。");
            if (records.existsPassedByResourceId(id))
                throw new BusinessException("存在已通过预约，不能删除资源。");
            if (records.findAll().stream().anyMatch(record -> id.equals(record.getResourceId())
                    && record.getStatus() == ReserveStatus.PENDING))
                throw new BusinessException("存在待审核预约，不能删除资源。");
            resources.removeAndSave(resource);
            return Result.success("资源删除成功。");
        }
    }

    /**
     * 将资源流按资源 ID 升序排列并包装为查询结果。
     *
     * @param stream 资源流
     * @param successMsg 结果非空时的提示
     * @param emptyMsg 结果为空时的提示
     * @return 排序后的资源列表结果
     */
    private Result<List<CampusResource>> collectResourceQuery(
            Stream<CampusResource> stream, String successMsg, String emptyMsg) {
        return ServiceSupport.collectQuery(stream.sorted(Comparator.comparing(CampusResource::getId)),
                successMsg, emptyMsg);
    }

    /**
     * 按 ID 查找资源，不存在时抛出异常。
     *
     * @param id 资源 ID
     * @param message 资源不存在时的异常提示
     * @return 匹配的共享资源实体
     * @throws ResourceNotFoundException 资源不存在时抛出
     */
    private CampusResource requireResource(String id, String message) {
        CampusResource found = resources.findById(id);
        if (found == null) throw new ResourceNotFoundException(message);
        return found;
    }

    /**
     * 生成当前资源集合中未使用的资源 ID。
     *
     * @return 新的 UUID 资源 ID
     */
    private String generateResourceId() {
        return TextUtil.uniqueUuid(id -> resources.findById(id) != null);
    }

    /**
     * 校验当前用户为管理员。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户不是管理员时抛出
     */
    private void ensureAdmin(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以管理校园资源。", UserRole.ADMIN);
    }
}
