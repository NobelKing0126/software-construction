package dao.file;

import dao.UserDao;
import dao.base.CachedDao;
import entity.User;
import enums.UserRole;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 {@code user.txt} 的用户 DAO。
 * <p>
 * 首次获取单例时由 {@link FileStorage} 加载全部用户到内存，查询返回共享实体；
 * 修改实体或增删后，调用方需显式调用 {@link #save()} 写回整个文件。
 */
public class FileUserDao extends CachedDao<User> implements UserDao {
    private static final String FILE_NAME = "user.txt";
    private static final int FIELD_COUNT = 4;
    private static final int USERNAME = 0, PASSWORD = 1, ROLE = 2, REGISTER_TIME = 3;
    private static FileUserDao instance;

    /**
     * 加载用户文件并配置整表保存回调。
     *
     * @throws common.exception.DataAccessException 用户文件读取或解析失败时抛出
     */
    private FileUserDao() {
        super(FileStorage.load(FILE_NAME, FileUserDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileUserDao::formatRecord));
    }

    /**
     * 获取用户 DAO 的线程安全懒加载单例。
     *
     * @return 全局共享的用户 DAO 实例
     */
    public static synchronized FileUserDao getInstance() {
        if (instance == null) instance = new FileUserDao();
        return instance;
    }

    /**
     * 将字段数组列表解析为用户集合。
     *
     * @param records 从用户文件读取的字段数组列表
     * @return 解析后的用户列表
     * @throws IllegalArgumentException 记录字段数量或角色代码无效时抛出
     * @throws java.time.format.DateTimeParseException 注册时间格式无效时抛出
     */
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

    /**
     * 将用户实体格式化为用户文件的字段数组。
     *
     * @param user 待格式化的用户
     * @return 依次包含用户名、密码、角色代码和注册时间的字段数组
     */
    private static String[] formatRecord(User user) {
        return new String[]{user.getUsername(), user.getPassword(), user.getRole().getCode(),
                user.getRegisterTime().toString()};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }
}
