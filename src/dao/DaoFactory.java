package dao;
import dao.impl.*;
import utils.ConfigUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Supplier;
/** Storage-specific DAO registry. Temurin JDK 8. */
public final class DaoFactory {
    private static final Map<String, Map<Class<?>, Supplier<?>>> REGISTRY =
            new HashMap<String, Map<Class<?>, Supplier<?>>>();
    static {
        register("file", UserDao.class, FileUserDao::getInstance);
        register("file", ResourceDao.class, FileResourceDao::getInstance);
        register("file", ReserveRecordDao.class, FileReserveRecordDao::getInstance);
        register("file", OperationLogDao.class, FileOperationLogDao::getInstance);
        Properties config = ConfigUtil.load("application.properties");
        JdbcUtil.Settings jdbc = new JdbcUtil.Settings(config.getProperty("db.driver"),
                config.getProperty("db.url"), config.getProperty("db.user"),
                config.getProperty("db.password"));
        register("db", UserDao.class, () -> DBUserDao.getInstance(jdbc));
        register("db", ResourceDao.class, () -> DBResourceDao.getInstance(jdbc));
        register("db", ReserveRecordDao.class, () -> DBReserveRecordDao.getInstance(jdbc));
        register("db", OperationLogDao.class, () -> DBOperationLogDao.getInstance(jdbc));
    }
    private DaoFactory() {
    }
    public static UserDao getUserDao() { return getDao(UserDao.class); }
    public static ResourceDao getResourceDao() { return getDao(ResourceDao.class); }
    public static ReserveRecordDao getReserveRecordDao() { return getDao(ReserveRecordDao.class); }
    public static OperationLogDao getOperationLogDao() { return getDao(OperationLogDao.class); }
    public static <T> T getDao(Class<T> type) {
        Map<Class<?>, Supplier<?>> storage = REGISTRY.get(ConfigUtil.getStorageType());
        Supplier<?> supplier = storage == null ? null : storage.get(type);
        if (supplier == null) throw new IllegalArgumentException("未注册的 DAO 类型：" + type.getName());
        return type.cast(supplier.get());
    }
    public static synchronized <T> void register(String storage, Class<T> type,
            Supplier<? extends T> supplier) {
        REGISTRY.computeIfAbsent(storage, key -> new HashMap<Class<?>, Supplier<?>>())
                .put(type, supplier);
    }
}
