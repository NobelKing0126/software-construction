package ui.console;

import common.DataAccessException;
import common.util.ThreadPoolUtil;
import dao.DaoFactory;
import view.ConsoleOutput;
import view.MainView;

public class SystemMain {
    public static void main(String[] args) {
        startApplication();
    }

    private static void startApplication() {
        try {
            if (!initializeData()) {
                return;
            }
            initializeOperationLogs();
            new MainView().start();
        } finally {
            ThreadPoolUtil.shutdown();
        }
    }

    private static void initializeOperationLogs() {
        try {
            DaoFactory.getOperationLogDao().findAll();
        } catch (DataAccessException e) {
            ConsoleOutput.showFailure(e.getMessage());
        }
    }

    private static boolean initializeData() {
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
}
