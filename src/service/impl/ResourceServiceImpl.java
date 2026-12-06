package service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import common.Result;
import common.annotation.OperationLog;
import dao.DaoFactory;
import dao.ReserveRecordDao;
import dao.ResourceDao;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;
import enums.ReserveStatus;
import enums.UserRole;
import common.BusinessException;
import common.DataAccessException;
import common.InvalidResourceStatusException;
import common.ParameterEmptyException;
import common.ResourceNotFoundException;
import service.ResourceService;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class ResourceServiceImpl extends AbstractService implements ResourceService {
    private static final ResourceServiceImpl INSTANCE = new ResourceServiceImpl();

    private final ResourceDao resources;
    private final ReserveRecordDao records;
    // 与预约 Service 共用 resources 监视器；先取它，再进入各 DAO 的 items 锁。

    private ResourceServiceImpl() {
        this.resources = DaoFactory.getResourceDao();
        this.records = DaoFactory.getReserveRecordDao();
    }

    public static ResourceServiceImpl getInstance() {
        return INSTANCE;
    }

    @Override
    @OperationLog("新增校园资源")
    public Result<CampusResource> addResource(User user, String name, String type,
            String location, String description) {
        ensureAdmin(user);
        if (name == null || name.isEmpty()) {
            throw new ParameterEmptyException("资源名称不能为空。");
        }

        synchronized (resources) {
            String id = generateResourceId();
            CampusResource resource = new CampusResource(id, name, type, ResourceStatus.AVAILABLE, location,
                    description);
            resources.add(resource);
            try {
                resources.save();
            } catch (DataAccessException e) {
                resources.remove(resource);
                throw e;
            }
            return Result.success("资源新增成功，资源 ID：" + id, resource);
        }
    }

    @Override
    public Result<List<CampusResource>> queryAllResources(User user) {
        ensureAdmin(user);
        synchronized (resources) {
            return collectResourceQuery(resources.findAll().stream(),
                    "查询全部资源成功。", "当前没有校园资源。");
        }
    }

    @Override
    public Result<List<CampusResource>> queryAvailableResources(User user) {
        requireRole(user, "只有学生可以查询可预约资源。", UserRole.STUDENT);
        synchronized (resources) {
            return collectResourceQuery(resources.findAll().stream()
                    .filter(resource -> resource.getStatus() == ResourceStatus.AVAILABLE),
                    "查询可预约资源成功。", "当前没有可预约资源。");
        }
    }

    @Override
    public Result<List<CampusResource>> queryResourcesByName(User user, String keyword) {
        requireRole(user, "当前账号角色无资源操作权限。", UserRole.ADMIN, UserRole.STUDENT);
        boolean admin = user.getRole() == UserRole.ADMIN;
        if (keyword == null || keyword.isEmpty()) {
            throw new ParameterEmptyException("资源名称关键词不能为空。");
        }
        synchronized (resources) {
            return collectResourceQuery(resources.findAll().stream()
                    .filter(resource -> admin || resource.getStatus() == ResourceStatus.AVAILABLE)
                    .filter(resource -> resource.getName().contains(keyword)),
                    "按名称查询资源成功。", "未找到匹配的资源。");
        }
    }

    @Override
    public Result<CampusResource> queryResourceById(User user, String id) {
        requireRole(user, "当前账号角色无资源操作权限。", UserRole.ADMIN, UserRole.STUDENT);
        synchronized (resources) {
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
        synchronized (resources) {
            requireResource(id, "资源不存在，无法修改。");
        }
    }

    @Override
    @OperationLog("修改校园资源")
    public Result<CampusResource> modifyResource(User user, String id, String name,
            String type, String location, ResourceStatus status) {
        ensureAdmin(user);
        synchronized (resources) {
            CampusResource resource = requireResource(id, "资源不存在，无法修改。");
            if (name == null || name.isEmpty()) {
                throw new ParameterEmptyException("资源名称不能为空。");
            }
            if (status == null) {
                throw new InvalidResourceStatusException("资源状态不能为空。");
            }
            if (status != ResourceStatus.OCCUPIED && records.existsPassedByResourceId(id)) {
                throw new BusinessException("资源存在已通过预约，状态必须保持 OCCUPIED。");
            }

            String oldName = resource.getName();
            String oldType = resource.getType();
            String oldLocation = resource.getLocation();
            ResourceStatus oldStatus = resource.getStatus();
            resource.setName(name);
            resource.setType(type);
            resource.setLocation(location);
            resource.setStatus(status);
            try {
                resources.save();
            } catch (DataAccessException e) {
                resource.setName(oldName);
                resource.setType(oldType);
                resource.setLocation(oldLocation);
                resource.setStatus(oldStatus);
                throw e;
            }
            return Result.success("资源修改成功。", resource);
        }
    }

    @Override
    @OperationLog("删除校园资源")
    public Result<Void> deleteResource(User user, String id) {
        ensureAdmin(user);
        synchronized (resources) {
            CampusResource resource = requireResource(id, "资源不存在，无法删除。");
            if (records.existsPassedByResourceId(id)) {
                throw new BusinessException("存在已通过预约，不能删除资源。");
            }
            if (records.findAll().stream().anyMatch(record -> id.equals(record.getResourceId())
                    && record.getStatus() == ReserveStatus.PENDING)) {
                throw new BusinessException("存在待审核预约，不能删除资源。");
            }
            resources.removeAndSave(resource);
            return Result.success("资源删除成功。");
        }
    }

    private Result<List<CampusResource>> collectResourceQuery(
            Stream<CampusResource> stream, String successMsg, String emptyMsg) {
        return collectQuery(stream.sorted(Comparator.comparing(CampusResource::getId)),
                successMsg, emptyMsg);
    }

    private CampusResource requireResource(String id, String message) {
        CampusResource found = resources.findById(id);
        if (found == null) {
            throw new ResourceNotFoundException(message);
        }
        return found;
    }

    private String generateResourceId() {
        String id;
        do {
            id = UUID.randomUUID().toString();
        } while (resources.findById(id) != null);
        return id;
    }

    private void ensureAdmin(User user) {
        requireRole(user, "权限不足，仅管理员可以管理校园资源。", UserRole.ADMIN);
    }
}
