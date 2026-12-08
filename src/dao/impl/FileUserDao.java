package dao.impl;

import dao.UserDao;
import entity.User;
import enums.UserRole;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FileUserDao extends AbstractFileDao<User> implements UserDao {
    private static final String FILE_NAME = "user.txt";
    private static FileUserDao instance;

    private FileUserDao() {
        super(FILE_NAME, FileUserDao::parseRecords, FileUserDao::formatRecord);
    }

    public static synchronized FileUserDao getInstance() {
        if (instance == null) {
            instance = new FileUserDao();
        }
        return instance;
    }

    private static List<User> parseRecords(List<String[]> records) {
        List<User> users = new ArrayList<User>();
        for (String[] fields : records) {
            if (fields.length != 4) {
                throw new IllegalArgumentException("用户数据文件格式错误。");
            }
            users.add(new User(fields[0], fields[1], UserRole.fromCode(fields[2]),
                    LocalDateTime.parse(fields[3])));
        }
        return users;
    }

    private static String[] formatRecord(User user) {
        return new String[] {user.getUsername(), user.getPassword(), user.getRole().getCode(),
                user.getRegisterTime().toString()};
    }

    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }

    @Override
    public void remove(User user) {
        synchronized (items) {
            items.remove(user);
        }
    }
}
