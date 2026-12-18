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

public class ResourceServiceImpl implements ResourceService {
    private static ResourceServiceImpl instance;
    private final ResourceDao resources;
    private final ReserveRecordDao records;

    private ResourceServiceImpl() {
        resources = DaoFactory.getResourceDao();
        records = DaoFactory.getReserveRecordDao();
    }

    public static synchronized ResourceServiceImpl getInstance() {
        if (instance == null) instance = new ResourceServiceImpl();
        return instance;
    }

    @Override
    public void requireAdminAccess(User user) {
        ensureAdmin(user);
    }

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

    @Override
    public Result<List<CampusResource>> queryAllResources(User user) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return collectResourceQuery(resources.findAll().stream(),
                    "查询全部资源成功。", "当前没有校园资源。");
        }
    }

    @Override
    public Result<List<CampusResource>> queryAvailableResources(User user) {
        ServiceSupport.requireRole(user, "只有学生可以查询可预约资源。", UserRole.STUDENT);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            return collectResourceQuery(resources.findAll().stream()
                            .filter(resource -> resource.getStatus() == ResourceStatus.AVAILABLE),
                    "查询可预约资源成功。", "当前没有可预约资源。");
        }
    }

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

    @Override
    public void requireResourceForModification(User user, String id) {
        ensureAdmin(user);
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            requireResource(id, "资源不存在，无法修改。");
        }
    }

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

    private Result<List<CampusResource>> collectResourceQuery(
            Stream<CampusResource> stream, String successMsg, String emptyMsg) {
        return ServiceSupport.collectQuery(stream.sorted(Comparator.comparing(CampusResource::getId)),
                successMsg, emptyMsg);
    }

    private CampusResource requireResource(String id, String message) {
        CampusResource found = resources.findById(id);
        if (found == null) throw new ResourceNotFoundException(message);
        return found;
    }

    private String generateResourceId() {
        return TextUtil.uniqueUuid(id -> resources.findById(id) != null);
    }

    private void ensureAdmin(User user) {
        ServiceSupport.requireRole(user, "权限不足，仅管理员可以管理校园资源。", UserRole.ADMIN);
    }
}
