package view;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import common.Result;
import controller.ResourceController;
import entity.CampusResource;
import entity.User;
import enums.ResourceStatus;
import enums.UserRole;
final class ResourceConsole {
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private static final Set<UserRole> STUDENT =
            Collections.unmodifiableSet(EnumSet.of(UserRole.STUDENT));
    private static final Set<UserRole> BOTH = Collections.unmodifiableSet(
            EnumSet.of(UserRole.ADMIN, UserRole.STUDENT));
    private final ResourceController controller;
    ResourceConsole(ResourceController controller) {
        this.controller = controller;
    }
    void register(ConsoleMenu menu, ConsoleInput input, User user) {
        menu.add("1", "新增资源", ADMIN, controller::requireAdminAccess,
                () -> show(readAndAddResource(input, user)));
        menu.add("1", "查询可预约资源", STUDENT, null,
                () -> show(controller.queryAvailableResources(user)));
        menu.add("2", "查询全部资源", ADMIN, controller::requireAdminAccess,
                () -> show(controller.queryAllResources(user)));
        menu.add("3", "修改资源", ADMIN, controller::requireAdminAccess,
                () -> show(readAndModifyResource(input, user)));
        menu.add("4", "删除资源", ADMIN, controller::requireAdminAccess,
                () -> show(controller.deleteResource(user,
                        input.readText("请输入要删除的资源 ID："))));
        menu.add("5", "按名称查询资源", BOTH, null,
                () -> show(controller.queryResourcesByName(user,
                        input.readText("请输入资源名称关键词："))));
        menu.add("6", "按 ID 查询资源", BOTH, null,
                () -> show(controller.queryResourceById(user,
                        input.readText("请输入资源 ID："))));
    }
    private void show(Result<?> result) { ConsoleOutput.showResult(result); }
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
