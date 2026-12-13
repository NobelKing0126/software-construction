package view;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import controller.ReserveController;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.UserRole;
final class ReserveConsole {
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private static final Set<UserRole> STUDENT =
            Collections.unmodifiableSet(EnumSet.of(UserRole.STUDENT));
    private final ReserveController controller;
    ReserveConsole(ReserveController controller) {
        this.controller = controller;
    }
    void register(ConsoleMenu menu, ConsoleInput input, User user) {
        menu.add("7", "查询全部预约", ADMIN, controller::requireAdminReserveAccess,
                () -> show(controller.queryAllReserves(user)));
        menu.add("8", "按记录 ID 审核预约", ADMIN, controller::requireAdminReserveAccess,
                () -> show(readAndAuditReserve(input, user)));
        menu.add("9", "按条件查询预约", ADMIN, controller::requireAdminReserveAccess,
                () -> show(readAndQueryReserves(input, user)));
        menu.add("13", "查看全部待审核预约", ADMIN, controller::requireAdminReserveAccess,
                () -> show(controller.queryPendingReserves(user)));
        menu.add("10", "提交预约申请", STUDENT, controller::requireStudentAccess,
                () -> show(readAndSubmitReserve(input, user)));
        menu.add("11", "查询我的预约", STUDENT, controller::requireStudentAccess,
                () -> show(controller.queryMyReserves(user)));
        menu.add("12", "取消我的预约", STUDENT, controller::requireStudentAccess,
                () -> show(controller.cancelReserve(user,
                        input.readText("请输入要取消的预约记录 ID："))));
    }
    private void show(common.Result<?> result) { ConsoleOutput.showResult(result); }
    private common.Result<ReserveRecord> readAndSubmitReserve(ConsoleInput input, User user) {
        String resourceId = input.readText("请输入可预约资源 ID：");
        LocalDateTime start = input.readReserveTime("请输入开始时间（yyyy-MM-dd HH:mm）：");
        LocalDateTime end = input.readReserveTime("请输入结束时间（yyyy-MM-dd HH:mm）：");
        String remark = input.readRaw("请输入备注（可留空）：");
        return controller.submitReserve(user, resourceId, start, end, remark);
    }
    private common.Result<ReserveRecord> readAndAuditReserve(ConsoleInput input, User user) {
        String recordId = input.readText("请输入要审核的预约记录 ID：");
        AuditDecision decision = input.readAuditDecision("请选择审核结果");
        String rejectReason = "";
        if (decision == AuditDecision.REJECT) {
            rejectReason = input.readRaw("请输入驳回原因：");
        }
        return controller.auditReserve(user, recordId, decision, rejectReason);
    }
    private common.Result<List<ReserveRecord>> readAndQueryReserves(ConsoleInput input, User user) {
        ReserveQueryField field = input.readReserveQueryField("查询条件");
        return controller.queryReserves(user, field, input.readText("请输入查询值："));
    }
}
