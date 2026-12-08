package dao.impl;

import dao.UserDao;
import entity.User;
import enums.UserRole;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

// MySQL implementation of the existing in-memory UserDao contract. Temurin JDK 8.
public final class DBUserDao extends AbstractJdbcDao<User> implements UserDao {
    private static DBUserDao instance;

    private DBUserDao() {
        super("campus_users",
                "SELECT username, password_text, role, register_time FROM campus_users ORDER BY sort_order",
                "INSERT INTO campus_users (sort_order, username, password_text, role, register_time) VALUES (?, ?, ?, ?, ?)",
                DBUserDao::read, DBUserDao::bind);
    }

    public static synchronized DBUserDao getInstance() {
        if (instance == null) {
            instance = new DBUserDao();
        }
        return instance;
    }

    private static User read(ResultSet result) throws SQLException {
        return new User(result.getString("username"), result.getString("password_text"),
                UserRole.fromCode(result.getString("role")),
                result.getTimestamp("register_time").toLocalDateTime());
    }

    private static void bind(PreparedStatement statement, User user, int order) throws SQLException {
        statement.setInt(1, order);
        statement.setString(2, user.getUsername());
        statement.setString(3, user.getPassword());
        statement.setString(4, user.getRole().getCode());
        statement.setTimestamp(5, Timestamp.valueOf(user.getRegisterTime()));
    }

    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }
}
