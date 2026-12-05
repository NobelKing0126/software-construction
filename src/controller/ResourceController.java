package controller;

import java.util.List;

import common.PermissionDeniedException;
import common.Result;
import common.util.ObjectReflectUtil;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;
import enums.UserRole;
import service.ResourceService;
import service.ServiceFactory;

public final class ResourceController extends ControllerSupport {
    private final ResourceService resourceService = ServiceFactory.getResourceService();

    public Result<Void> requireAdminAccess(User user) {
        return check(() -> {
            if (ObjectReflectUtil.isAllFieldNull(user) || user.getRole() != UserRole.ADMIN) {
                throw new PermissionDeniedException("权限不足，仅管理员可以管理校园资源。");
            }
        });
    }

    public Result<CampusResource> addResource(User user, String name, String type,
                                              String location, String description) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "addResource",
                new Class<?>[] {User.class, String.class, String.class, String.class, String.class},
                user, user, name, type, location, description));
    }

    public Result<List<CampusResource>> queryAllResources(User user) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "queryAllResources",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<List<CampusResource>> queryAvailableResources(User user) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "queryAvailableResources",
                new Class<?>[] {User.class}, user, user));
    }

    public Result<List<CampusResource>> queryResourcesByName(User user, String keyword) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "queryResourcesByName",
                new Class<?>[] {User.class, String.class}, user, user, keyword));
    }

    public Result<CampusResource> queryResourceById(User user, String id) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "queryResourceById",
                new Class<?>[] {User.class, String.class}, user, user, id));
    }

    public Result<Void> requireResourceForModification(User user, String id) {
        return check(() -> invokeVoid(resourceService, ResourceService.class, "requireResourceForModification",
                new Class<?>[] {User.class, String.class}, user, user, id));
    }

    public Result<CampusResource> modifyResource(User user, String id, String name,
                                                 String type, String location, ResourceStatus status) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "modifyResource",
                new Class<?>[] {User.class, String.class, String.class, String.class, String.class,
                        ResourceStatus.class}, user, user, id, name, type, location, status));
    }

    public Result<Void> deleteResource(User user, String id) {
        return execute(() -> invokeResult(resourceService, ResourceService.class, "deleteResource",
                new Class<?>[] {User.class, String.class}, user, user, id));
    }
}
