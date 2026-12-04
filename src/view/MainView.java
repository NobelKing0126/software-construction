package view;

import java.util.Scanner;

import common.BusinessException;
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

    public void start() {
        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleInput input = new ConsoleInput(scanner);
            while (true) {
                try {
                    ConsoleOutput.showMainMenu();
                    String choice = input.readText("");
                    switch (choice) {
                        case "1":
                            login(input);
                            break;
                        case "2":
                            register(input);
                            break;
                        case "0":
                            System.out.println("已退出系统。");
                            return;
                        default:
                            System.out.println("无效选项，请重新选择。");
                            break;
                    }
                } catch (ConsoleInput.EndOfInputException e) {
                    System.out.println("输入已结束，已退出系统。");
                    return;
                } catch (BusinessException e) {
                    ConsoleOutput.showFailure(e.getMessage());
                } catch (RuntimeException e) {
                    ConsoleOutput.showUnexpectedFailure(e);
                }
            }
        }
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
        MenuView menu = user.getRole() == UserRole.ADMIN
                ? new AdminView(input, user, resources, reserves)
                : new StudentView(input, user, resources, reserves);
        menu.start();
    }

    private void register(ConsoleInput input) {
        String username = input.readText("请输入注册账号：");
        String password = input.readPassword("请输入注册密码：");
        ConsoleOutput.showResult(users.register(username, password));
    }
}
