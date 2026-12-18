package dao.jdbc;

import dao.UserDao;
import dao.base.CachedDao;
import entity.User;
import enums.UserRole;
import utils.JdbcUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * 基于 {@code campus_users} 表的用户 JDBC DAO。
 * <p>
 * 首次获取单例时按 {@code sort_order} 加载全部用户到内存，之后的增删改由
 * {@link JdbcStorage#save} 在一个事务中整表写回；查询返回共享实体。
 */
public final class DBUserDao extends CachedDao<User> implements UserDao {
    private static DBUserDao instance;

    /**
     * 从数据库加载用户并配置事务性整表保存回调。
     *
     * @param settings JDBC 连接配置
     * @throws common.exception.DataAccessException 用户数据读取或映射失败时抛出
     */
    private DBUserDao(JdbcUtil.Settings settings) {
        super(JdbcStorage.load(settings,
                        "SELECT username, password_text, role, register_time FROM campus_users ORDER BY sort_order",
                        DBUserDao::read, "读取"),
                items -> JdbcStorage.save(settings, "campus_users",
                        "INSERT INTO campus_users (sort_order, username, password_text, role, register_time) VALUES (?, ?, ?, ?, ?)",
                        items, DBUserDao::bind));
    }

    /**
     * 使用首次调用提供的配置创建并返回用户 DAO 单例。
     *
     * @param settings JDBC 连接配置
     * @return 全局共享的用户 DAO 实例
     */
    public static synchronized DBUserDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBUserDao(settings);
        return instance;
    }

    /**
     * 将结果集当前行映射为用户实体。
     *
     * @param result 已定位到当前行的结果集
     * @return 用户实体
     * @throws SQLException 读取列值失败时抛出
     */
    private static User read(ResultSet result) throws SQLException {
        return new User(result.getString("username"), result.getString("password_text"),
                UserRole.fromCode(result.getString("role")),
                result.getTimestamp("register_time").toLocalDateTime());
    }

    /**
     * 将用户字段绑定到插入语句。
     *
     * @param statement 用户表插入语句
     * @param user 待插入用户
     * @param order 用户列表中的顺序索引
     * @throws SQLException 绑定参数失败时抛出
     */
    private static void bind(PreparedStatement statement, User user, int order) throws SQLException {
        int i = 1;
        statement.setInt(i++, order);
        statement.setString(i++, user.getUsername());
        statement.setString(i++, user.getPassword());
        statement.setString(i++, user.getRole().getCode());
        statement.setTimestamp(i, Timestamp.valueOf(user.getRegisterTime()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }
}
