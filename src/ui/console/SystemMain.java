package ui.console;

import dao.DaoFactory;
import dao.ReserveRecordDao;
import dao.ResourceDao;
import dao.UserDao;
import exception.BusinessException;
import service.ServiceFactory;
import service.UserService;
import utils.Result;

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
            loadUsers();
            loadResources();
            loadReserves();
            return true;
        } catch (BusinessException e) {
            ConsoleOutput.showResult(Result.fail(e.getMessage()));
            return false;
        }
    }

    private static ConsoleSession createSession() {
        UserService userService = ServiceFactory.getUserService();
        ResourceConsole resourceConsole = new ResourceConsole(ServiceFactory.getResourceService());
        ReserveConsole reserveConsole = new ReserveConsole(ServiceFactory.getReserveRecordService());
        return new ConsoleSession(userService, resourceConsole, reserveConsole);
    }

    private static UserDao loadUsers() {
        try {
            return DaoFactory.getUserDao();
        } catch (Exception | ExceptionInInitializerError e) {
            throw new BusinessException("用户数据加载失败，请检查 user.txt。");
        }
    }

    private static ResourceDao loadResources() {
        try {
            return DaoFactory.getResourceDao();
        } catch (Exception | ExceptionInInitializerError e) {
            throw new BusinessException("资源数据加载失败，请检查 resource.txt。");
        }
    }

    private static ReserveRecordDao loadReserves() {
        try {
            return DaoFactory.getReserveRecordDao();
        } catch (Exception | ExceptionInInitializerError e) {
            throw new BusinessException("预约数据加载失败，请检查 reserve.txt。");
        }
    }
}
