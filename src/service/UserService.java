package service;

import common.Result;
import entity.User;

/**
 * 用户业务接口，提供登录、注册和资源访问权限校验。
 * <p>
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 */
public interface UserService {
    /**
     * 校验账号和密码并登录。
     *
     * @param username 登录用户名
     * @param password 明文密码
     * @return 登录成功时返回包含匹配用户的 {@link Result}
     * @throws common.exception.ParameterEmptyException 用户名为空白，或密码为 {@code null}/空字符串时抛出
     * @throws common.exception.UserNotFoundException 用户名对应用户不存在时抛出
     * @throws common.exception.PasswordErrorException 密码不匹配时抛出
     */
    Result<User> login(String username, String password);

    /**
     * 注册新的学生账号。
     *
     * @param username 新账号用户名
     * @param password 明文密码，长度至少为 6
     * @return 注册成功时返回包含新学生的 {@link Result}
     * @throws common.exception.ParameterEmptyException 用户名为空白，或密码为 {@code null}、空字符串、长度不足 6 时抛出
     * @throws common.exception.UserAlreadyExistsException 用户名已存在时抛出
     * @throws common.exception.DataAccessException 新用户保存失败时抛出，此时内存新增会回滚
     */
    Result<User> register(String username, String password);

    /**
     * 校验用户是否具有资源查询或操作权限。
     *
     * @param user 当前操作用户
     * @throws common.exception.PermissionDeniedException 用户为空、角色为空或不是管理员/学生时抛出
     */
    void requireResourceAccess(User user);
}
