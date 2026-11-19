package ui.console;

import dao.DaoFactory;
import exception.DataAccessException;
import service.ServiceFactory;
import service.UserService;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class SystemMain {
    public static void main(String[] args) {
        if (!initializeData()) {
            return;
        }
        ConsoleSession session = createSession();
        session.run();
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

    private static ConsoleSession createSession() {
        UserService userService = ServiceFactory.getUserService();
        ResourceConsole resourceConsole = new ResourceConsole(ServiceFactory.getResourceService());
        ReserveConsole reserveConsole = new ReserveConsole(ServiceFactory.getReserveRecordService());
        return new ConsoleSession(userService, resourceConsole, reserveConsole);
    }
}
