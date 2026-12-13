package view;
import java.util.List;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import common.BusinessException;
import common.Result;
import controller.OperationLogController;
import controller.ReserveController;
import entity.OperationLogRecord;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import entity.User;
import enums.ReserveStatus;
import enums.UserRole;
// Guide reference code. Target runtime: Temurin JDK 8 (1.8.0_504).
final class StatisticsConsole {
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private final ReserveController controller = new ReserveController();
    void register(ConsoleMenu menu, ConsoleInput input, User user) {
        menu.add("14", "资源使用统计", ADMIN, controller::requireAdminReserveAccess,
                () -> showResourceStats(controller.queryResourceStats(user)));
        menu.add("15", "热门资源排行", ADMIN, controller::requireAdminReserveAccess,
                () -> showResourceStats(controller.queryHotResources(user, readTopN(input))));
        menu.add("16", "用户预约统计", ADMIN, controller::requireAdminReserveAccess,
                () -> showUserStats(controller.queryUserStats(user)));
        menu.add("17", "预约状态汇总", ADMIN, controller::requireAdminReserveAccess,
                () -> showStatusSummary(controller.queryStatusSummary(user)));
    }
    private int readTopN(ConsoleInput input) {
        String value = input.readText("请输入 TopN（正整数）：");
        try {
            int topN = Integer.parseInt(value);
            if (topN <= 0) {
                throw new BusinessException("TopN 必须为正整数。");
            }
            return topN;
        } catch (NumberFormatException e) {
            throw new BusinessException("TopN 必须为正整数。");
        }
    }
    private void showResourceStats(Result<List<ResourceStatDTO>> result) {
        System.out.println(result.getMsg());
        if (!result.isSuccess() || result.getData().isEmpty()) {
            return;
        }
        System.out.println("资源 ID | 资源名称 | 申请总数 | 通过 | 驳回 | 取消 | 通过率");
        for (ResourceStatDTO item : result.getData()) {
            System.out.printf(Locale.ROOT, "%s | %s | %d | %d | %d | %d | %.2f%%%n",
                    item.getResourceId(), item.getResourceName(), item.getTotalApplyCount(),
                    item.getPassCount(), item.getRejectCount(), item.getCancelCount(),
                    item.getPassRate() * 100);
        }
    }
    private void showUserStats(Result<List<UserReserveStatDTO>> result) {
        System.out.println(result.getMsg());
        if (!result.isSuccess() || result.getData().isEmpty()) {
            return;
        }
        System.out.println("申请人 | 申请总数 | 通过 | 驳回");
        for (UserReserveStatDTO item : result.getData()) {
            System.out.printf("%s | %d | %d | %d%n", item.getApplicantUsername(),
                    item.getTotalApplyCount(), item.getPassCount(), item.getRejectCount());
        }
    }
    private void showStatusSummary(Result<Map<ReserveStatus, Long>> result) {
        System.out.println(result.getMsg());
        if (!result.isSuccess()) {
            return;
        }
        System.out.println("预约状态 | 数量");
        for (Map.Entry<ReserveStatus, Long> entry : result.getData().entrySet()) {
            System.out.printf("%s | %d%n", entry.getKey(), entry.getValue());
        }
    }
}

final class OperationLogConsole {
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private final OperationLogController controller = new OperationLogController();
    void register(ConsoleMenu menu, User user, ConsoleInput input) {
        menu.add("18", "查看全部操作日志", ADMIN, controller::requireAdminAccess,
                () -> showLogs(controller.queryAllLogs(user)));
        menu.add("19", "按用户名查询操作日志", ADMIN, controller::requireAdminAccess,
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
