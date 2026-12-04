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
            return invokeResult(userService, UserService.class, "login",
                    new Class<?>[] {String.class, String.class}, null, username, password);
        });
    }

    public Result<User> register(String username, String password) {
        return execute(() -> invokeResult(userService, UserService.class, "register",
                new Class<?>[] {String.class, String.class}, null, username, password));
    }

    public Result<Void> requireResourceAccess(User user) {
        return check(() -> invokeVoid(userService, UserService.class, "requireResourceAccess",
                new Class<?>[] {User.class}, user, user));
    }
}
