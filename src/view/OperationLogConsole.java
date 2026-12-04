package view;

import java.util.List;

import common.Result;
import controller.OperationLogController;
import entity.OperationLogRecord;
import entity.User;

// Target runtime: Temurin JDK 8 (1.8.0_504).
final class OperationLogConsole {
    private final OperationLogController controller = new OperationLogController();

    boolean handleChoice(ConsoleInput input, User user, String choice) {
        if (!"18".equals(choice) && !"19".equals(choice)) {
            return false;
        }
        Result<Void> access = controller.requireAdminAccess(user);
        if (!access.isSuccess()) {
            ConsoleOutput.showResult(access);
            return true;
        }
        if ("18".equals(choice)) {
            showLogs(controller.queryAllLogs(user));
        } else {
            String username = input.readText("请输入查询用户名：");
            showLogs(controller.queryLogsByUsername(user, username));
        }
        return true;
    }

    private void showLogs(Result<List<OperationLogRecord>> result) {
        System.out.println(result.getMsg());
        if (!result.isSuccess()) {
            return;
        }
        for (OperationLogRecord record : result.getData()) {
            System.out.println("日志 ID：" + record.getLogId());
            System.out.println("操作用户：" + record.getUsername());
            System.out.println("操作时间：" + record.getOperateTime());
            System.out.println("方法全限定名：" + record.getMethodFullName());
            System.out.println("操作描述：" + record.getOperationDesc());
            System.out.println("参数摘要：" + record.getParams());
            System.out.println("结果摘要：" + record.getResultInfo());
            System.out.println("异常信息：" + record.getExceptionMsg());
            System.out.println();
        }
    }
}
