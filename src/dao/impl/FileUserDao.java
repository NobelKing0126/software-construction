package dao.impl;

import dao.UserDao;
import entity.User;
import utils.FileUtil;

import java.io.IOException;

public class FileUserDao extends AbstractFileDao<User> implements UserDao {
    private static final FileUserDao INSTANCE;

    static {
        try {
            INSTANCE = new FileUserDao();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FileUserDao() throws IOException {
        super(FileUtil.loadUsers());
    }

    public static FileUserDao getInstance() {
        return INSTANCE;
    }

    @Override
    public User findByUsername(String username) {
        return findFirst(user -> user.getUsername().equals(username));
    }

    @Override
    public void save() throws IOException {
        FileUtil.saveUsers(items);
    }
}
