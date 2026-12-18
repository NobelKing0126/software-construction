package dao.file;

import dao.UserDao;
import dao.base.CachedDao;
import entity.User;
import enums.UserRole;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FileUserDao extends CachedDao<User> implements UserDao {
    private static final String FILE_NAME = "user.txt";
    private static final int FIELD_COUNT = 4;
    private static final int USERNAME = 0, PASSWORD = 1, ROLE = 2, REGISTER_TIME = 3;
    private static FileUserDao instance;

    private FileUserDao() {
        super(FileStorage.load(FILE_NAME, FileUserDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileUserDao::formatRecord));
    }

    public static synchronized FileUserDao getInstance() {
        if (instance == null) instance = new FileUserDao();
        return instance;
    }

    private static List<User> parseRecords(List<String[]> records) {
        List<User> users = new ArrayList<>();
        for (String[] fields : records) {
            if (fields.length != FIELD_COUNT) {
                throw new IllegalArgumentException("用户数据文件格式错误。");
            }
            users.add(new User(fields[USERNAME], fields[PASSWORD], UserRole.fromCode(fields[ROLE]),
                    LocalDateTime.parse(fields[REGISTER_TIME])));
        }
        return users;
    }

    private static String[] formatRecord(User user) {
        return new String[]{user.getUsername(), user.getPassword(), user.getRole().getCode(),
                user.getRegisterTime().toString()};
    }

    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }
}
