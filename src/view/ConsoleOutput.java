package view;

import java.util.List;

import common.Result;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class ConsoleOutput {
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
            "14. 资源使用统计",
            "15. 热门资源排行",
            "16. 用户预约统计",
            "17. 预约状态汇总",
            "18. 查看全部操作日志",
            "19. 按用户名查询操作日志",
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

    public static void showMainMenu() {
        System.out.print(MAIN_MENU);
    }

    public static void showResourceMenu(boolean admin) {
        System.out.print(admin ? ADMIN_RESOURCE_MENU : STUDENT_RESOURCE_MENU);
    }

    public static void showResult(Result<?> result) {
        System.out.println(result.getMsg());
        if (result.isSuccess() && result.getData() != null) {
            if (result.getData() instanceof List<?>) {
                for (Object item : (List<?>) result.getData()) {
                    System.out.println(format(item));
                }
            } else {
                System.out.println(format(result.getData()));
            }
        }
    }

    public static void showFailure(String message) {
        showResult(Result.fail(message));
    }

    public static void showUnexpectedFailure(Throwable error) {
        showFailure("系统操作失败，请稍后重试。");
        // 诊断仅输出异常类型和调用位置，避免异常消息包含输入数据。
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            System.err.println(cause.getClass().getName());
            for (StackTraceElement frame : cause.getStackTrace()) {
                System.err.println("\tat " + frame);
            }
        }
    }

    private static String format(Object value) {
        if (value instanceof User) {
            User user = (User) value;
            return "User{username='" + user.getUsername() + '\''
                    + ", role='" + (user.getRole() == null ? null : user.getRole().getCode()) + '\''
                    + ", registerTime=" + user.getRegisterTime()
                    + '}';
        }
        if (value instanceof CampusResource) {
            CampusResource resource = (CampusResource) value;
            return "CampusResource{id='" + resource.getId() + '\''
                    + ", name='" + resource.getName() + '\''
                    + ", type='" + resource.getType() + '\''
                    + ", status='" + resource.getStatus() + '\''
                    + ", location='" + resource.getLocation() + '\''
                    + ", description='" + resource.getDescription() + '\''
                    + '}';
        }
        if (value instanceof ReserveRecord) {
            ReserveRecord record = (ReserveRecord) value;
            return "ReserveRecord{recordId='" + record.getRecordId() + '\''
                    + ", resourceId='" + record.getResourceId() + '\''
                    + ", applicantUsername='" + record.getApplicantUsername() + '\''
                    + ", applyTime=" + record.getApplyTime()
                    + ", reserveStartTime=" + record.getReserveStartTime()
                    + ", reserveEndTime=" + record.getReserveEndTime()
                    + ", status=" + record.getStatus()
                    + ", remark='" + record.getRemark() + '\''
                    + ", rejectReason='" + record.getRejectReason() + '\''
                    + ", auditTime=" + (record.getAuditTime() == null ? "未记录" : record.getAuditTime())
                    + '}';
        }
        return String.valueOf(value);
    }
}
