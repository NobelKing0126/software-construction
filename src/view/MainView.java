package view;
import java.util.Scanner;
import common.Result;
import controller.ReserveController;
import controller.ResourceController;
import controller.UserController;
import entity.User;
import enums.UserRole;
public final class MainView {
    private final UserController users = new UserController();
    private final ResourceConsole resources = new ResourceConsole(new ResourceController());
    private final ReserveConsole reserves = new ReserveConsole(new ReserveController());
    private final StatisticsConsole statistics = new StatisticsConsole();
    private final OperationLogConsole logs = new OperationLogConsole();
    public void start() {
        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleInput input = new ConsoleInput(scanner);
            try {
                mainMenu(input).run();
            } catch (ConsoleInput.EndOfInputException e) {
                System.out.println("输入已结束，已退出系统。");
            }
        }
    }
    private ConsoleMenu mainMenu(ConsoleInput input) {
        ConsoleMenu menu = new ConsoleMenu(input, null, "校园资源预约系统", "已退出系统。");
        menu.add("1", "登录", () -> login(input));
        menu.add("2", "注册", () -> register(input));
        return menu;
    }
    private void login(ConsoleInput input) {
        String username = input.readText("请输入账号：");
        String password = input.readPassword("请输入密码：");
        common.Result<User> result = users.login(username, password);
        System.out.println(result.getMsg());
        if (!result.isSuccess()) {
            return;
        }
        User user = result.getData();
        Result<Void> access = users.requireResourceAccess(user);
        if (!access.isSuccess()) {
            ConsoleOutput.showResult(access);
            return;
        }
        String title = user.getRole() == UserRole.ADMIN
                ? "管理员资源管理菜单" : "学生资源查询菜单";
        ConsoleMenu menu = new ConsoleMenu(input, user, title, "已退出登录。");
        resources.register(menu, input, user);
        reserves.register(menu, input, user);
        statistics.register(menu, input, user);
        logs.register(menu, user, input);
        menu.run();
    }
    private void register(ConsoleInput input) {
        String username = input.readText("请输入注册账号：");
        String password = input.readPassword("请输入注册密码：");
        ConsoleOutput.showResult(users.register(username, password));
    }
}
