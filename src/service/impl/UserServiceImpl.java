package service.impl;

import common.Result;
import common.annotation.OperationLog;
import common.exception.ParameterEmptyException;
import common.exception.PasswordErrorException;
import common.exception.UserAlreadyExistsException;
import common.exception.UserNotFoundException;
import dao.DaoFactory;
import dao.UserDao;
import entity.User;
import enums.UserRole;
import service.UserService;
import utils.TextUtil;

import java.time.LocalDateTime;

/**
 * 用户业务实现，提供登录、注册和资源访问权限校验。
 * <p>
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public class UserServiceImpl implements UserService {
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static UserServiceImpl instance;
    private final UserDao users;

    /**
     * 初始化单例并绑定用户 DAO。
     */
    private UserServiceImpl() {
        this.users = DaoFactory.getUserDao();
    }

    /**
     * 获取用户服务的线程安全懒加载单例。
     *
     * @return 全局共享的用户服务实例
     */
    public static synchronized UserServiceImpl getInstance() {
        if (instance == null) instance = new UserServiceImpl();
        return instance;
    }

    /**
     * 校验账号和密码后完成登录。
     *
     * @param username 登录用户名，不能为空白
     * @param password 明文密码，不能为 {@code null} 或空字符串
     * @return 包含匹配用户的成功结果
     * @throws ParameterEmptyException 用户名或密码为空时抛出
     * @throws UserNotFoundException 用户不存在时抛出
     * @throws PasswordErrorException 密码错误时抛出
     */
    @Override
    @OperationLog(value = "用户登录", authentication = true)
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

    /**
     * 校验参数与用户名唯一性后注册学生账号。
     * <p>
     * 注册在领域锁内完成；若保存失败，会从内存集合移除刚加入的用户。
     *
     * @param username 新账号用户名，不能为空白
     * @param password 明文密码，不能为 {@code null} 且长度至少为 6
     * @return 包含新注册学生的成功结果
     * @throws ParameterEmptyException 用户名或密码不符合要求时抛出
     * @throws UserAlreadyExistsException 用户名已存在时抛出
     * @throws common.exception.DataAccessException 保存失败时抛出，此时新增用户会回滚
     */
    @Override
    @OperationLog(value = "用户注册", authentication = true)
    public Result<User> register(String username, String password) {
        if (!isUsernameValid(username)) {
            throw new ParameterEmptyException("账号不能为空。");
        }
        if (!isPasswordValid(password)) {
            throw new ParameterEmptyException("密码不能为空且长度不能少于" + MIN_PASSWORD_LENGTH + "位。");
        }
        synchronized (ServiceSupport.DOMAIN_LOCK) {
            if (users.findByUsername(username) != null) {
                throw new UserAlreadyExistsException("账号已存在，注册失败。");
            }
            User user = new User(username, password, UserRole.STUDENT, LocalDateTime.now());
            users.add(user);
            ServiceSupport.persistOrRollback(users::save, () -> users.remove(user));
            return Result.success("注册成功。", user);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void requireResourceAccess(User user) {
        ServiceSupport.requireRole(user, "当前账号角色无资源操作权限。",
                UserRole.ADMIN, UserRole.STUDENT);
    }

    /**
     * 判断用户名是否为非空白字符串。
     *
     * @param username 待校验用户名
     * @return 用户名不为 {@code null} 且去除首尾空白后非空时返回 {@code true}
     */
    private boolean isUsernameValid(String username) {
        return !TextUtil.isBlank(username);
    }

    /**
     * 判断密码是否满足注册长度要求。
     *
     * @param password 待校验密码
     * @return 密码不为 {@code null} 且长度不少于 6 时返回 {@code true}
     */
    private boolean isPasswordValid(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }
}
