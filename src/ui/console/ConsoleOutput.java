package ui.console;

import java.util.List;

import utils.Result;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
final class ConsoleOutput {
    private static final String MAIN_MENU = String.join(System.lineSeparator(),
            "校园资源预约系统",
            "1. 登录",
            "2. 注册",
            "0. 退出",
            "请选择：");
    private static final String ADMIN_RESOURCE_MENU = String.join(System.lineSeparator(),
            "管理员资源管理菜单",
            "1. 新增资源",
            "2. 查询全部资源",
            "3. 修改资源",
            "4. 删除资源",
            "5. 按名称查询资源",
            "6. 按 ID 查询资源",
            "7. 查询全部预约",
            "8. 按记录 ID 审核预约",
            "9. 按条件查询预约",
            "13. 查看全部待审核预约",
            "0. 退出登录",
            "请选择：");
    private static final String STUDENT_RESOURCE_MENU = String.join(System.lineSeparator(),
            "学生资源查询菜单",
            "1. 查询可预约资源",
            "5. 按名称查询资源",
            "6. 按 ID 查询资源",
            "10. 提交预约申请",
            "11. 查询我的预约",
            "12. 取消我的预约",
            "0. 退出登录",
            "请选择：");

    private ConsoleOutput() {
    }

    static void showMainMenu() {
        System.out.print(MAIN_MENU);
    }

    static void showResourceMenu(boolean admin) {
        System.out.print(admin ? ADMIN_RESOURCE_MENU : STUDENT_RESOURCE_MENU);
    }

    static void showResult(Result<?> result) {
        System.out.println(result.getMsg());
        if (result.isSuccess() && result.getData() != null) {
            if (result.getData() instanceof List<?>) {
                for (Object item : (List<?>) result.getData()) {
                    System.out.println(item);
                }
            } else {
                System.out.println(result.getData());
            }
        }
    }
}
