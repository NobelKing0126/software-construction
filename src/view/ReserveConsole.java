package view;

import java.time.LocalDateTime;
import java.util.List;

import controller.ReserveController;
import entity.ReserveRecord;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;

final class ReserveConsole {
    private final ReserveController controller;

    ReserveConsole(ReserveController controller) {
        this.controller = controller;
    }

    boolean handleChoice(ConsoleInput input, User user, String choice) {
        common.Result<Void> access;
        switch (choice) {
            case "7":
            case "8":
            case "9":
            case "13":
                access = controller.requireAdminReserveAccess(user);
                break;
            case "10":
            case "11":
            case "12":
                access = controller.requireStudentAccess(user);
                break;
            default:
                return false;
        }
        if (!access.isSuccess()) {
            ConsoleOutput.showResult(access);
            return true;
        }

        common.Result<?> result;
        switch (choice) {
            case "7":
                result = controller.queryAllReserves(user);
                break;
            case "8":
                result = readAndAuditReserve(input, user);
                break;
            case "9":
                result = readAndQueryReserves(input, user);
                break;
            case "13":
                result = controller.queryPendingReserves(user);
                break;
            case "10":
                result = readAndSubmitReserve(input, user);
                break;
            case "11":
                result = controller.queryMyReserves(user);
                break;
            default:
                result = controller.cancelReserve(user, input.readText("请输入要取消的预约记录 ID："));
                break;
        }
        ConsoleOutput.showResult(result);
        return true;
    }

    private common.Result<ReserveRecord> readAndSubmitReserve(ConsoleInput input, User user) {
        String resourceId = input.readText("请输入可预约资源 ID：");
        LocalDateTime start = input.readReserveTime("请输入开始时间（yyyy-MM-dd HH:mm）：");
        LocalDateTime end = input.readReserveTime("请输入结束时间（yyyy-MM-dd HH:mm）：");
        String remark = input.readRaw("请输入备注（可留空）：");
        return controller.submitReserve(user, resourceId, start, end, remark);
    }

    private common.Result<ReserveRecord> readAndAuditReserve(ConsoleInput input, User user) {
        String recordId = input.readText("请输入要审核的预约记录 ID：");
        AuditDecision decision = input.readAuditDecision("请选择审核结果（1. 通过  2. 驳回）：");
        String rejectReason = "";
        if (decision == AuditDecision.REJECT) {
            rejectReason = input.readRaw("请输入驳回原因：");
        }
        return controller.auditReserve(user, recordId, decision, rejectReason);
    }

    private common.Result<List<ReserveRecord>> readAndQueryReserves(ConsoleInput input, User user) {
        ReserveQueryField field = input.readReserveQueryField(
                "查询条件（1. 资源 ID  2. 申请人  3. 预约状态）：");
        return controller.queryReserves(user, field, input.readText("请输入查询值："));
    }
}
