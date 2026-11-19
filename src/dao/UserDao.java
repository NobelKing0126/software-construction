package dao;

import entity.User;

public interface UserDao extends BaseDao<User> {
    // 未找到时返回 null。
    User findByUsername(String username);

    // 仅从内存删除，不自动保存。
    void remove(User user);
}
