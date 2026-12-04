package view;

import common.Result;
import controller.ResourceController;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;
import enums.UserRole;

final class ResourceConsole {
    private final ResourceController controller;

    ResourceConsole(ResourceController controller) {
        this.controller = controller;
    }

    boolean handleChoice(ConsoleInput input, User user, String choice) {
        if ("2".equals(choice) || "3".equals(choice) || "4".equals(choice)) {
            Result<Void> access = controller.requireAdminAccess(user);
            if (!access.isSuccess()) {
                ConsoleOutput.showResult(access);
                return true;
            }
        }

        Result<?> result;
        switch (choice) {
            case "1":
                result = user.getRole() == UserRole.ADMIN
                        ? readAndAddResource(input, user)
                        : controller.queryAvailableResources(user);
                break;
            case "2":
                result = controller.queryAllResources(user);
                break;
            case "3":
                result = readAndModifyResource(input, user);
                break;
            case "4":
                result = controller.deleteResource(user, input.readText("请输入要删除的资源 ID："));
                break;
            case "5":
                result = controller.queryResourcesByName(user,
                        input.readText("请输入资源名称关键词："));
                break;
            case "6":
                result = controller.queryResourceById(user, input.readText("请输入资源 ID："));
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
        return controller.addResource(user, name, type, location, description);
    }

    private Result<?> readAndModifyResource(ConsoleInput input, User user) {
        String id = input.readText("请输入要修改的资源 ID：");
        Result<Void> check = controller.requireResourceForModification(user, id);
        if (!check.isSuccess()) {
            return check;
        }
        String name = input.readText("请输入新的资源名称：");
        String type = input.readText("请输入新的资源类型：");
        String location = input.readText("请输入新的资源位置：");
        ResourceStatus status = input.readResourceStatus("请输入新的资源状态：");
        return controller.modifyResource(user, id, name, type, location, status);
    }
}
