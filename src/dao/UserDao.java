package dao;

import entity.User;

public interface UserDao extends BaseDao<User> {
    User findByUsername(String username);
}
