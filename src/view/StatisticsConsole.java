package view;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import common.BusinessException;
import common.Result;
import controller.ReserveController;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import entity.User;
import enums.ReserveStatus;

// Guide reference code. Target runtime: Temurin JDK 8 (1.8.0_504).
final class StatisticsConsole {
    private final ReserveController controller = new ReserveController();

    boolean handleChoice(ConsoleInput input, User user, String choice) {
        if (!"14".equals(choice) && !"15".equals(choice)
                && !"16".equals(choice) && !"17".equals(choice)) {
            return false;
        }
        Result<Void> access = controller.requireAdminReserveAccess(user);
        if (!access.isSuccess()) {
            ConsoleOutput.showResult(access);
            return true;
        }
        switch (choice) {
            case "14":
                showResourceStats(controller.queryResourceStats(user));
                break;
            case "15":
                showResourceStats(controller.queryHotResources(user, readTopN(input)));
                break;
            case "16":
                showUserStats(controller.queryUserStats(user));
                break;
            default:
                showStatusSummary(controller.queryStatusSummary(user));
                break;
        }
        return true;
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
