package view;
import java.util.List;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import common.Result;
import common.exception.BusinessException;
import controller.ReserveController;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import entity.User;
import enums.ReserveStatus;
import enums.UserRole;
// Guide reference code. Target runtime: Temurin JDK 8 (1.8.0_504).
final class StatisticsConsole {
    private static final double PERCENT_SCALE = 100;
    private static final Set<UserRole> ADMIN = Collections.unmodifiableSet(EnumSet.of(UserRole.ADMIN));
    private final ReserveController controller = new ReserveController();
    void register(ConsoleMenu menu, ConsoleInput input, User user) {
        menu.add("资源使用统计", ADMIN, controller::requireAdminReserveAccess,
                () -> showResourceStats(controller.queryResourceStats(user)));
        menu.add("热门资源排行", ADMIN, controller::requireAdminReserveAccess,
                () -> showResourceStats(controller.queryHotResources(user, readTopN(input))));
        menu.add("用户预约统计", ADMIN, controller::requireAdminReserveAccess,
                () -> showUserStats(controller.queryUserStats(user)));
        menu.add("预约状态汇总", ADMIN, controller::requireAdminReserveAccess,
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
                    item.getPassRate() * PERCENT_SCALE);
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
