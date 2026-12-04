package view;

import common.BusinessException;
import entity.User;

abstract class MenuView {
    private final ConsoleInput input;
    private final User user;
    private final ResourceConsole resourses;
    private final ReserveConsole reserves;
    private final StatisticsConsole statistics = new StatisticsConsole();
    private final OperationLogConsole logs = new OperationLogConsole();


    MenuView(ConsoleInput input, User user,  ResourceConsole resourses, ReserveConsole reserves) {
        this.input = input;
        this.user = user;
        this.resourses = resourses;
        this.reserves = reserves;
    }

    abstract void showMenu();

    final void start() {
        while (true) {
            try {
                showMenu();
                String choice = input.readText("");
                if ("0".equals(choice)) {
                    System.out.println("已退出登录。");
                    return;
                }
                if (!resourses.handleChoice(input, user, choice)
                        && !reserves.handleChoice(input, user, choice)
                        && !statistics.handleChoice(input, user, choice)
                        && !logs.handleChoice(input, user, choice)) {
                    System.out.println("无效选项，请重新选择。");
                }
            } catch (ConsoleInput.EndOfInputException e){
                throw e;
            } catch (BusinessException e) {
                ConsoleOutput.showFailure(e.getMessage());
            } catch (RuntimeException e) {
                ConsoleOutput.showUnexpectedFailure(e);
            }
        }
    }
}
