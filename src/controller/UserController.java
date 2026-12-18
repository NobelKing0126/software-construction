package controller;

import common.Result;
import entity.User;
import service.ServiceFactory;
import service.UserService;

public final class UserController extends ControllerSupport {
    private final UserService userService = ServiceFactory.getLoggedService(UserService.class);

    public Result<User> login(String username, String password) {
        return execute(() -> userService.login(username, password));
    }

    public Result<User> register(String username, String password) {
        return execute(() -> userService.register(username, password));
    }

    public Result<Void> requireResourceAccess(User user) {
        return check(() -> userService.requireResourceAccess(user));
    }
}
