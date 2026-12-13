package view;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import common.BusinessException;
import common.Result;
import entity.User;
import enums.UserRole;
final class ConsoleMenu {
    static final String EXIT_KEY = "0";
    static final class Item {
        private final String key, label;
        private final Set<UserRole> roles;
        private final Function<User, Result<Void>> accessGuard;
        private final Runnable action;
        private Item(String key, String label, Set<UserRole> roles,
                Function<User, Result<Void>> accessGuard, Runnable action) {
            this.key = key;
            this.label = label;
            this.roles = roles;
            this.accessGuard = accessGuard;
            this.action = action;
        }
    }
    private final ConsoleInput input;
    private final User user;
    private final String title, exitMessage;
    private final List<Item> items = new ArrayList<Item>();
    ConsoleMenu(ConsoleInput input, User user, String title, String exitMessage) {
        this.input = input;
        this.user = user;
        this.title = title;
        this.exitMessage = exitMessage;
    }
    void add(String key, String label, Runnable action) {
        add(key, label, Collections.<UserRole>emptySet(), null, action);
    }
    void add(String key, String label, Set<UserRole> roles,
            Function<User, Result<Void>> guard, Runnable action) {
        items.add(new Item(key, label, roles, guard, action));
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
        Item item = find(choice, true);
        if (item == null) {
            Item forbidden = find(choice, false);
            if (forbidden == null) {
                System.out.println("无效选项，请重新选择。");
            } else {
                Result<Void> access = forbidden.accessGuard == null
                        ? Result.fail("权限不足。") : forbidden.accessGuard.apply(user);
                ConsoleOutput.showResult(access.isSuccess() ? Result.fail("权限不足。") : access);
            }
            return;
        }
        if (item.accessGuard != null) {
            Result<Void> access = item.accessGuard.apply(user);
            if (!access.isSuccess()) {
                ConsoleOutput.showResult(access);
                return;
            }
        }
        item.action.run();
    }
    private Item find(String key, boolean visibleOnly) {
        for (Item item : items) {
            boolean visible = item.roles.isEmpty() || user != null && item.roles.contains(user.getRole());
            if (item.key.equals(key) && (!visibleOnly || visible)) return item;
        }
        return null;
    }
    private void render() {
        System.out.println(title);
        for (Item item : items) {
            if (find(item.key, true) == item) System.out.println(item.key + ". " + item.label);
        }
        System.out.println(EXIT_KEY + ". 退出");
        System.out.print("请选择：");
    }
}
