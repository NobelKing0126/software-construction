package dao;

import dao.file.FileOperationLogDao;
import dao.file.FileReserveRecordDao;
import dao.file.FileResourceDao;
import dao.file.FileUserDao;
import dao.jdbc.DBOperationLogDao;
import dao.jdbc.DBReserveRecordDao;
import dao.jdbc.DBResourceDao;
import dao.jdbc.DBUserDao;
import enums.StorageType;
import utils.ConfigUtil;
import utils.JdbcUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Supplier;

/**
 * Storage-specific DAO registry. Temurin JDK 8.
 */
public final class DaoFactory {
    private static final Map<StorageType, Map<Class<?>, Supplier<?>>> REGISTRY =
            new HashMap<>();

    static {
        register(StorageType.FILE, UserDao.class, FileUserDao::getInstance);
        register(StorageType.FILE, ResourceDao.class, FileResourceDao::getInstance);
        register(StorageType.FILE, ReserveRecordDao.class, FileReserveRecordDao::getInstance);
        register(StorageType.FILE, OperationLogDao.class, FileOperationLogDao::getInstance);
        Properties config = ConfigUtil.load("application.properties");
        JdbcUtil.Settings jdbc = new JdbcUtil.Settings(config.getProperty("db.driver"),
                config.getProperty("db.url"), config.getProperty("db.user"),
                config.getProperty("db.password"));
        register(StorageType.DB, UserDao.class, () -> DBUserDao.getInstance(jdbc));
        register(StorageType.DB, ResourceDao.class, () -> DBResourceDao.getInstance(jdbc));
        register(StorageType.DB, ReserveRecordDao.class, () -> DBReserveRecordDao.getInstance(jdbc));
        register(StorageType.DB, OperationLogDao.class, () -> DBOperationLogDao.getInstance(jdbc));
    }

    private DaoFactory() {
    }

    public static UserDao getUserDao() {
        return getDao(UserDao.class);
    }

    public static ResourceDao getResourceDao() {
        return getDao(ResourceDao.class);
    }

    public static ReserveRecordDao getReserveRecordDao() {
        return getDao(ReserveRecordDao.class);
    }

    public static OperationLogDao getOperationLogDao() {
        return getDao(OperationLogDao.class);
    }

    public static <T> T getDao(Class<T> type) {
        Map<Class<?>, Supplier<?>> storage =
                REGISTRY.get(StorageType.fromCode(ConfigUtil.getStorageType()));
        Supplier<?> supplier = storage == null ? null : storage.get(type);
        if (supplier == null) throw new IllegalArgumentException("未注册的 DAO 类型：" + type.getName());
        return type.cast(supplier.get());
    }

    public static synchronized <T> void register(StorageType storage, Class<T> type,
                                                 Supplier<? extends T> supplier) {
        REGISTRY.computeIfAbsent(storage, key -> new HashMap<>())
                .put(type, supplier);
    }
}
