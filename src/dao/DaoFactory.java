package dao;

import dao.impl.FileOperationLogDao;
import dao.impl.FileReserveRecordDao;
import dao.impl.FileResourceDao;
import dao.impl.FileUserDao;
import dao.impl.DBOperationLogDao;
import dao.impl.DBReserveRecordDao;
import dao.impl.DBResourceDao;
import dao.impl.DBUserDao;
import utils.ConfigUtil;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class DaoFactory {
    private static final boolean DATABASE = "db".equals(ConfigUtil.getStorageType());

    private DaoFactory() {
    }

    public static UserDao getUserDao() {
        return DATABASE ? DBUserDao.getInstance() : FileUserDao.getInstance();
    }

    public static ResourceDao getResourceDao() {
        return DATABASE ? DBResourceDao.getInstance() : FileResourceDao.getInstance();
    }

    public static ReserveRecordDao getReserveRecordDao() {
        return DATABASE ? DBReserveRecordDao.getInstance() : FileReserveRecordDao.getInstance();
    }

    public static OperationLogDao getOperationLogDao() {
        return DATABASE ? DBOperationLogDao.getInstance() : FileOperationLogDao.getInstance();
    }
}
