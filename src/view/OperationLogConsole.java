package view;

import common.Result;
import controller.OperationLogController;
import entity.OperationLogRecord;
import entity.User;
import enums.UserRole;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

final class OperationLogConsole {
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private final OperationLogController controller = new OperationLogController();

    void register(ConsoleMenu menu, User user, ConsoleInput input) {
        menu.add("查看全部操作日志", ADMIN, controller::requireAdminAccess,
                () -> showLogs(controller.queryAllLogs(user)));
        menu.add("按用户名查询操作日志", ADMIN, controller::requireAdminAccess,
                () -> showLogs(controller.queryLogsByUsername(user,
                        input.readText("请输入查询用户名："))));
    }

    private void showLogs(Result<List<OperationLogRecord>> result) {
        System.out.println(result.getMsg());
        if (!result.isSuccess()) return;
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
