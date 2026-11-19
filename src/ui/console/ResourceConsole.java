package ui.console;

import entity.CampusResource;
import entity.ResourceStatus;
import entity.User;
import entity.UserRole;
import exception.PermissionDeniedException;
import service.ResourceService;
import utils.Result;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
final class ResourceConsole {
    private final ResourceService resourceService;

    ResourceConsole(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    // 返回是否识别该选项；未识别时不读取输入或调用 Service。
    boolean handleChoice(ConsoleInput input, User user, String choice) {
        Result<?> result;
        switch (choice) {
            case "1":
                result = user.getRole() == UserRole.ADMIN
                        ? readAndAddResource(input, user)
                        : resourceService.queryAvailableResources(user);
                break;
            case "2":
                requireAdmin(user);
                result = resourceService.queryAllResources(user);
                break;
            case "3":
                requireAdmin(user);
                result = readAndModifyResource(input, user);
                break;
            case "4":
                requireAdmin(user);
                result = readAndDeleteResource(input, user);
                break;
            case "5":
                result = resourceService.queryResourcesByName(user,
                        input.readText("请输入资源名称关键词："));
                break;
            case "6":
                result = resourceService.queryResourceById(user, input.readText("请输入资源 ID："));
                break;
            default:
                return false;
        }
        ConsoleOutput.showResult(result);
        return true;
    }

    private Result<CampusResource> readAndAddResource(ConsoleInput input, User user) {
        String name = input.readText("请输入资源名称：");
        String type = input.readText("请输入资源类型：");
        String location = input.readText("请输入资源位置：");
        String description = input.readText("请输入资源描述：");
        return resourceService.addResource(user, name, type, location, description);
    }

    private Result<CampusResource> readAndModifyResource(ConsoleInput input, User user) {
        String id = input.readText("请输入要修改的资源 ID：");
        resourceService.requireResourceForModification(user, id);
        String name = input.readText("请输入新的资源名称：");
        String type = input.readText("请输入新的资源类型：");
        String location = input.readText("请输入新的资源位置：");
        ResourceStatus status = input.readResourceStatus("请输入新的资源状态：");
        return resourceService.modifyResource(user, id, name, type, location, status);
    }

    private Result<Void> readAndDeleteResource(ConsoleInput input, User user) {
        return resourceService.deleteResource(user, input.readText("请输入要删除的资源 ID："));
    }

    private void requireAdmin(User user) {
        if (user.getRole() != UserRole.ADMIN) {
            throw new PermissionDeniedException("权限不足，仅管理员可以管理校园资源。");
        }
    }
}
