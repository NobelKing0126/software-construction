package dao;

import entity.User;

/**
 * 用户数据访问接口。
 */
public interface UserDao extends BaseDao<User> {
    /**
     * 按用户名查询用户。
     *
     * @param username 待查询的用户名
     * @return 匹配的用户；未找到时返回 {@code null}。返回对象仍与 DAO 共享
     */
    User findByUsername(String username);
}
