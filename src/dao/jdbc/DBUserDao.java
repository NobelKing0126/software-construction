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

public final class DBUserDao extends CachedDao<User> implements UserDao {
    private static DBUserDao instance;

    private DBUserDao(JdbcUtil.Settings settings) {
        super(JdbcStorage.load(settings,
                        "SELECT username, password_text, role, register_time FROM campus_users ORDER BY sort_order",
                        DBUserDao::read, "读取"),
                items -> JdbcStorage.save(settings, "campus_users",
                        "INSERT INTO campus_users (sort_order, username, password_text, role, register_time) VALUES (?, ?, ?, ?, ?)",
                        items, DBUserDao::bind));
    }

    public static synchronized DBUserDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBUserDao(settings);
        return instance;
    }

    private static User read(ResultSet result) throws SQLException {
        return new User(result.getString("username"), result.getString("password_text"),
                UserRole.fromCode(result.getString("role")),
                result.getTimestamp("register_time").toLocalDateTime());
    }

    private static void bind(PreparedStatement statement, User user, int order) throws SQLException {
        int i = 1;
        statement.setInt(i++, order);
        statement.setString(i++, user.getUsername());
        statement.setString(i++, user.getPassword());
        statement.setString(i++, user.getRole().getCode());
        statement.setTimestamp(i, Timestamp.valueOf(user.getRegisterTime()));
    }

    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }
}
