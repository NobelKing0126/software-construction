package view;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import common.Result;
import common.exception.BusinessException;
import entity.User;
import enums.UserRole;
final class ConsoleMenu {
    static final String EXIT_KEY = "0";
    static final class Item {
        private final String label;
        private final Function<User, Result<Void>> accessGuard;
        private final Runnable action;
        private Item(String label, Function<User, Result<Void>> accessGuard, Runnable action) {
            this.label = label;
            this.accessGuard = accessGuard;
            this.action = action;
        }
    }
    private final ConsoleInput input;
    private final User user;
    private final String title, exitMessage;
    private final List<Item> visibleItems = new ArrayList<Item>();
    ConsoleMenu(ConsoleInput input, User user, String title, String exitMessage) {
        this.input = input;
        this.user = user;
        this.title = title;
        this.exitMessage = exitMessage;
    }
    void add(String label, Runnable action) {
        add(label, Collections.<UserRole>emptySet(), null, action);
    }
    void add(String label, Set<UserRole> roles,
            Function<User, Result<Void>> guard, Runnable action) {
        if (roles.isEmpty() || user != null && roles.contains(user.getRole())) {
            visibleItems.add(new Item(label, guard, action));
        }
    }
    void run() {
        while (true) {
            render();
            try {
                String choice = input.readText("");
                if (EXIT_KEY.equals(choice)) {
                    System.out.println(exitMessage);
                    return;
                }
                execute(choice);
            } catch (ConsoleInput.EndOfInputException e) {
                throw e;
            } catch (BusinessException e) {
                ConsoleOutput.showFailure(e.getMessage());
            } catch (RuntimeException e) {
                ConsoleOutput.showUnexpectedFailure(e);
            }
        }
    }
    private void execute(String choice) {
        int index;
        try {
            index = Integer.parseInt(choice) - 1;
        } catch (NumberFormatException e) {
            index = -1;
        }
        if (index < 0 || index >= visibleItems.size()) {
            System.out.println("无效选项，请重新选择。");
            return;
        }
        Item item = visibleItems.get(index);
        if (item.accessGuard != null) {
            Result<Void> access = item.accessGuard.apply(user);
            if (!access.isSuccess()) {
                ConsoleOutput.showResult(access);
                return;
            }
        }
        item.action.run();
    }
    private void render() {
        System.out.println(title);
        for (int i = 0; i < visibleItems.size(); i++) {
            System.out.println((i + 1) + ". " + visibleItems.get(i).label);
        }
        System.out.println(EXIT_KEY + ". 退出");
        System.out.print("请选择：");
    }
}
