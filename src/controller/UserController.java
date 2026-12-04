package controller;

import common.ParameterEmptyException;
import common.Result;
import entity.User;
import service.ServiceFactory;
import service.UserService;

public final class UserController extends ControllerSupport {
    private final UserService userService = ServiceFactory.getUserService();

    public Result<User> login(String username, String password) {
        return execute(() -> {
            if (username == null || username.trim().isEmpty()) {
                throw new ParameterEmptyException("账号不能为空。");
            }
            if (password == null || password.isEmpty()) {
                throw new ParameterEmptyException("密码不能为空。");
            }
            return userService.login(username, password);
        });
    }

    public Result<User> register(String username, String password) {
        return execute(() -> userService.register(username, password));
    }

    public Result<Void> requireResourceAccess(User user) {
        return check(() -> userService.requireResourceAccess(user));
    }
}
