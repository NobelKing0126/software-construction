package ui.console;

import java.time.LocalDateTime;
import java.util.List;

import entity.AuditDecision;
import entity.ReserveQueryField;
import entity.ReserveRecord;
import entity.User;
import service.ReserveRecordService;
import utils.Result;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
final class ReserveConsole {
    private final ReserveRecordService reserveService;

    ReserveConsole(ReserveRecordService reserveService) {
        this.reserveService = reserveService;
    }

    // 返回是否识别该选项；未识别时不读取输入或调用 Service。
    boolean handleChoice(ConsoleInput input, User user, String choice) {
        Result<?> result;
        switch (choice) {
            case "7":
                reserveService.requireAdminReserveAccess(user);
                result = reserveService.queryAllReserves(user);
                break;
            case "8":
                reserveService.requireAdminReserveAccess(user);
                result = readAndAuditReserve(input, user);
                break;
            case "9":
                reserveService.requireAdminReserveAccess(user);
                result = readAndQueryReserves(input, user);
                break;
            case "13":
                reserveService.requireAdminReserveAccess(user);
                result = reserveService.queryPendingReserves(user);
                break;
            case "10":
                reserveService.requireStudentAccess(user);
                result = readAndSubmitReserve(input, user);
                break;
            case "11":
                reserveService.requireStudentAccess(user);
                result = reserveService.queryMyReserves(user);
                break;
            case "12":
                reserveService.requireStudentAccess(user);
                result = readAndCancelReserve(input, user);
                break;
            default:
                return false;
        }
        ConsoleOutput.showResult(result);
        return true;
    }

    private Result<ReserveRecord> readAndSubmitReserve(ConsoleInput input, User user) {
        String resourceId = input.readText("请输入可预约资源 ID：");
        LocalDateTime start = input.readReserveTime("请输入开始时间（yyyy-MM-dd HH:mm）：");
        LocalDateTime end = input.readReserveTime("请输入结束时间（yyyy-MM-dd HH:mm）：");
        String remark = input.readRaw("请输入备注（可留空）：");
        return reserveService.submitReserve(user, resourceId, start, end, remark);
    }

    private Result<ReserveRecord> readAndCancelReserve(ConsoleInput input, User user) {
        return reserveService.cancelReserve(user, input.readText("请输入要取消的预约记录 ID："));
    }

    private Result<ReserveRecord> readAndAuditReserve(ConsoleInput input, User user) {
        String recordId = input.readText("请输入要审核的预约记录 ID：");
        AuditDecision decision = input.readAuditDecision("请选择审核结果（1. 通过  2. 驳回）：");
        String rejectReason = "";
        if (decision == AuditDecision.REJECT) {
            rejectReason = input.readRaw("请输入驳回原因：");
        }
        return reserveService.auditReserve(user, recordId, decision, rejectReason);
    }

    private Result<List<ReserveRecord>> readAndQueryReserves(ConsoleInput input, User user) {
        ReserveQueryField field = input.readReserveQueryField(
                "查询条件（1. 资源 ID  2. 申请人  3. 预约状态）：");
        return reserveService.queryReserves(user, field, input.readText("请输入查询值："));
    }
}
