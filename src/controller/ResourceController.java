package controller;

import common.Result;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;
import service.ResourceService;
import service.ServiceFactory;

import java.util.List;

public final class ResourceController extends ControllerSupport {
    private final ResourceService resourceService =
            ServiceFactory.getLoggedService(ResourceService.class);

    public Result<Void> requireAdminAccess(User user) {
        return check(() -> resourceService.requireAdminAccess(user));
    }

    public Result<CampusResource> addResource(User user, String name, String type,
                                              String location, String description) {
        return execute(() -> resourceService.addResource(user, name, type, location, description));
    }

    public Result<List<CampusResource>> queryAllResources(User user) {
        return execute(() -> resourceService.queryAllResources(user));
    }

    public Result<List<CampusResource>> queryAvailableResources(User user) {
        return execute(() -> resourceService.queryAvailableResources(user));
    }

    public Result<List<CampusResource>> queryResourcesByName(User user, String keyword) {
        return execute(() -> resourceService.queryResourcesByName(user, keyword));
    }

    public Result<CampusResource> queryResourceById(User user, String id) {
        return execute(() -> resourceService.queryResourceById(user, id));
    }

    public Result<Void> requireResourceForModification(User user, String id) {
        return check(() -> resourceService.requireResourceForModification(user, id));
    }

    public Result<CampusResource> modifyResource(User user, String id, String name,
                                                 String type, String location, ResourceStatus status) {
        return execute(() -> resourceService.modifyResource(user, id, name, type, location, status));
    }

    public Result<Void> deleteResource(User user, String id) {
        return execute(() -> resourceService.deleteResource(user, id));
    }
}
