package service;

import common.Result;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;

import java.util.List;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public interface ResourceService {
    void requireAdminAccess(User user);

    Result<CampusResource> addResource(User user, String name, String type,
                                       String location, String description);

    Result<List<CampusResource>> queryAllResources(User user);

    Result<List<CampusResource>> queryAvailableResources(User user);

    Result<List<CampusResource>> queryResourcesByName(User user, String keyword);

    Result<CampusResource> queryResourceById(User user, String id);

    void requireResourceForModification(User user, String id);

    Result<CampusResource> modifyResource(User user, String id, String name,
                                          String type, String location, ResourceStatus status);

    Result<Void> deleteResource(User user, String id);
}
