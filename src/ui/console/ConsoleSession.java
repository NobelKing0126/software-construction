package ui.console;

import java.util.Scanner;

import entity.User;
import entity.UserRole;
import exception.BusinessException;
import exception.DataAccessException;
import service.UserService;
import utils.Result;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
final class ConsoleSession {
    private final UserService userService;
    private final ResourceConsole resources;
    private final ReserveConsole reserves;

    ConsoleSession(UserService userService, ResourceConsole resources, ReserveConsole reserves) {
        this.userService = userService;
        this.resources = resources;
        this.reserves = reserves;
    }

    void run() {
        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleInput input = new ConsoleInput(scanner);
            while (true) {
                try {
                    ConsoleOutput.showMainMenu();
                    String choice = input.readText("");
                    if ("1".equals(choice)) {
                        login(input);
                    } else if ("2".equals(choice)) {
                        register(input);
                    } else if ("0".equals(choice)) {
                        System.out.println("已退出系统。");
                        return;
                    } else {
                        System.out.println("无效选项，请重新选择。");
                    }
                } catch (ConsoleInput.EndOfInputException e) {
                    System.out.println("输入已结束，已退出系统。");
                    return;
                } catch (DataAccessException | BusinessException e) {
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
        Result<User> result = userService.login(username, password);
        System.out.println(result.getMsg());
        if (result.isSuccess()) {
            runResourceMenu(input, result.getData());
        }
    }

    private void register(ConsoleInput input) {
        String username = input.readText("请输入注册账号：");
        String password = input.readPassword("请输入注册密码：");
        ConsoleOutput.showResult(userService.register(username, password));
    }

    private void runResourceMenu(ConsoleInput input, User user) {
        userService.requireResourceAccess(user);
        while (true) {
            try {
                ConsoleOutput.showResourceMenu(user.getRole() == UserRole.ADMIN);
                String choice = input.readText("");
                if ("0".equals(choice)) {
                    System.out.println("已退出登录。");
                    return;
                }
                if (!resources.handleChoice(input, user, choice)
                        && !reserves.handleChoice(input, user, choice)) {
                    System.out.println("无效选项，请重新选择。");
                }
            } catch (ConsoleInput.EndOfInputException e) {
                throw e;
            } catch (DataAccessException | BusinessException e) {
                ConsoleOutput.showFailure(e.getMessage());
            } catch (RuntimeException e) {
                ConsoleOutput.showUnexpectedFailure(e);
            }
        }
    }
}
