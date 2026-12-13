package ui.console;
import common.DataAccessException;
import common.util.ThreadPoolUtil;
import dao.DaoFactory;
import utils.ConfigUtil;
import view.ConsoleOutput;
import view.MainView;
public class SystemMain {
    public static void main(String[] args) {
        if (!initialize()) return;
        initializeLogsAndShutdownHook();
        runConsole();
    }
    private static boolean initialize() {
        ConfigUtil.getStorageType();
        return initializeCoreData();
    }
    private static void initializeLogsAndShutdownHook() {
        try {
            DaoFactory.getOperationLogDao().findAll();
        } catch (DataAccessException e) {
            ConsoleOutput.showFailure(e.getMessage());
        }
        Runtime.getRuntime().addShutdownHook(new Thread(ThreadPoolUtil::shutdown));
    }
    private static boolean initializeCoreData() {
        try {
            DaoFactory.getUserDao();
            DaoFactory.getResourceDao();
            DaoFactory.getReserveRecordDao();
            return true;
        } catch (DataAccessException e) {
            ConsoleOutput.showFailure(e.getMessage());
        } catch (ExceptionInInitializerError e) {
            Throwable cause = e.getCause();
            while (cause != null && !(cause instanceof DataAccessException)) {
                cause = cause.getCause();
            }
            if (cause instanceof DataAccessException) {
                ConsoleOutput.showFailure(cause.getMessage());
            } else {
                ConsoleOutput.showUnexpectedFailure(e);
            }
        } catch (RuntimeException e) {
            ConsoleOutput.showUnexpectedFailure(e);
        }
        return false;
    }
    private static void runConsole() {
        try {
            new MainView().start();
        } finally {
            ThreadPoolUtil.shutdown();
        }
    }
}
