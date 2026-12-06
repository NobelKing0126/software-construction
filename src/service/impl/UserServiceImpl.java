package service.impl;

import java.time.LocalDateTime;

import common.Result;
import common.annotation.OperationLog;
import dao.DaoFactory;
import dao.UserDao;
import entity.User;
import enums.UserRole;
import common.DataAccessException;
import common.ParameterEmptyException;
import common.PasswordErrorException;
import common.UserAlreadyExistsException;
import common.UserNotFoundException;
import service.UserService;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class UserServiceImpl extends AbstractService implements UserService {
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final UserServiceImpl INSTANCE = new UserServiceImpl();

    private final UserDao users;

    private UserServiceImpl() {
        this.users = DaoFactory.getUserDao();
    }

    public static UserServiceImpl getInstance() {
        return INSTANCE;
    }

    @Override
    @OperationLog("用户登录")
    public Result<User> login(String username, String password) {
        if (!isUsernameValid(username)) {
            throw new ParameterEmptyException("账号不能为空。");
        }
        if (password == null || password.isEmpty()) {
            throw new ParameterEmptyException("密码不能为空。");
        }
        User user = users.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("用户不存在，登录失败。");
        }
        if (!user.matchesPassword(password)) {
            throw new PasswordErrorException("密码错误，登录失败。");
        }
        return Result.success("登录成功，欢迎使用校园资源预约系统！", user);
    }

    @Override
    @OperationLog("用户注册")
    public Result<User> register(String username, String password) {
        if (!isUsernameValid(username)) {
            throw new ParameterEmptyException("账号不能为空。");
        }
        if (!isPasswordValid(password)) {
            throw new ParameterEmptyException("密码不能为空且长度不能少于" + MIN_PASSWORD_LENGTH + "位。");
        }
        synchronized (users) {
            if (users.findByUsername(username) != null) {
                throw new UserAlreadyExistsException("账号已存在，注册失败。");
            }

            User user = new User(username, password, UserRole.STUDENT, LocalDateTime.now());
            users.add(user);
            try {
                users.save();
            } catch (DataAccessException e) {
                users.remove(user);
                throw e;
            }
            return Result.success("注册成功。", user);
        }
    }

    @Override
    public void requireResourceAccess(User user) {
        requireRole(user, "当前账号角色无资源操作权限。", UserRole.ADMIN, UserRole.STUDENT);
    }

    private boolean isUsernameValid(String username) {
        return username != null && !username.trim().isEmpty();
    }

    private boolean isPasswordValid(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }
}
