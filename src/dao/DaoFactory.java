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
 * DAO 注册与获取工厂。
 * <p>
 * 工厂按 {@link StorageType} 维护 DAO 类型到供应器的映射，并根据 {@code application.properties}
 * 中的 {@code storageType} 选择文件或 JDBC 实现。具体实例由各 DAO 实现类的单例方法创建。
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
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

    /**
     * 工具类禁止外部实例化。
     */
    private DaoFactory() {
    }

    /**
     * 获取当前存储配置对应的用户 DAO。
     *
     * @return 用户 DAO 实例
     */
    public static UserDao getUserDao() {
        return getDao(UserDao.class);
    }

    /**
     * 获取当前存储配置对应的校园资源 DAO。
     *
     * @return 校园资源 DAO 实例
     */
    public static ResourceDao getResourceDao() {
        return getDao(ResourceDao.class);
    }

    /**
     * 获取当前存储配置对应的预约记录 DAO。
     *
     * @return 预约记录 DAO 实例
     */
    public static ReserveRecordDao getReserveRecordDao() {
        return getDao(ReserveRecordDao.class);
    }

    /**
     * 获取当前存储配置对应的操作日志 DAO。
     *
     * @return 操作日志 DAO 实例
     */
    public static OperationLogDao getOperationLogDao() {
        return getDao(OperationLogDao.class);
    }

    /**
     * 按 DAO 接口类型获取当前存储配置对应的实现。
     *
     * @param type DAO 接口类型
     * @param <T> DAO 接口类型
     * @return DAO 实例
     * @throws IllegalArgumentException 当前存储类型下未注册该 DAO 类型时抛出
     */
    public static <T> T getDao(Class<T> type) {
        Map<Class<?>, Supplier<?>> storage =
                REGISTRY.get(StorageType.fromCode(ConfigUtil.getStorageType()));
        Supplier<?> supplier = storage == null ? null : storage.get(type);
        if (supplier == null) throw new IllegalArgumentException("未注册的 DAO 类型：" + type.getName());
        return type.cast(supplier.get());
    }

    /**
     * 为指定存储类型注册或替换 DAO 供应器。
     *
     * @param storage 存储类型
     * @param type DAO 接口类型
     * @param supplier DAO 实例供应器
     * @param <T> DAO 接口类型
     */
    public static synchronized <T> void register(StorageType storage, Class<T> type,
                                                 Supplier<? extends T> supplier) {
        REGISTRY.computeIfAbsent(storage, key -> new HashMap<>())
                .put(type, supplier);
    }
}
