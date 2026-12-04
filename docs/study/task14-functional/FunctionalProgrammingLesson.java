import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Java 8 独立教学示例：不读取或修改正式项目的数据文件。
 * 嵌套类是为单文件运行准备的简化模型，不替代 src/entity 中的正式实体。
 * 统计按当前预约状态计算；总申请数包含四种状态。
 */
public class FunctionalProgrammingLesson {
    public enum ReserveStatus { PENDING, PASS, REJECT, CANCEL }

    public static class ReserveRecord {
        private final String recordId;
        private final String resourceId;
        private final String applicantUsername;
        private final ReserveStatus status;

        public ReserveRecord(String recordId, String resourceId,
                String applicantUsername, ReserveStatus status) {
            this.recordId = recordId;
            this.resourceId = resourceId;
            this.applicantUsername = applicantUsername;
            this.status = status;
        }

        public String getRecordId() { return recordId; }
        public String getResourceId() { return resourceId; }
        public String getApplicantUsername() { return applicantUsername; }
        public ReserveStatus getStatus() { return status; }
    }

    public static class CampusResource {
        private final String id;
        private final String name;

        public CampusResource(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public String getId() { return id; }
        public String getName() { return name; }
    }

    public static class ResourceStatDTO {
        private final String resourceId;
        private final String resourceName;
        private final long totalApplyCount;
        private final long passCount;
        private final long rejectCount;
        private final long cancelCount;
        private final double passRate;

        public ResourceStatDTO(String resourceId, String resourceName, long totalApplyCount,
                long passCount, long rejectCount, long cancelCount, double passRate) {
            this.resourceId = resourceId;
            this.resourceName = resourceName;
            this.totalApplyCount = totalApplyCount;
            this.passCount = passCount;
            this.rejectCount = rejectCount;
            this.cancelCount = cancelCount;
            this.passRate = passRate;
        }

        public String getResourceId() { return resourceId; }
        public String getResourceName() { return resourceName; }
        public long getTotalApplyCount() { return totalApplyCount; }
        public long getPassCount() { return passCount; }
        public long getRejectCount() { return rejectCount; }
        public long getCancelCount() { return cancelCount; }
        public double getPassRate() { return passRate; }

        @Override
        public String toString() {
            return String.format(Locale.ROOT,
                    "%s %s：总数=%d，通过=%d，驳回=%d，取消=%d，通过率=%.2f%%",
                    resourceId, resourceName, totalApplyCount, passCount,
                    rejectCount, cancelCount, passRate * 100);
        }
    }

    public static class UserReserveStatDTO {
        private final String applicantUsername;
        private final long totalApplyCount;
        private final long passCount;
        private final long rejectCount;

        public UserReserveStatDTO(String applicantUsername, long totalApplyCount,
                long passCount, long rejectCount) {
            this.applicantUsername = applicantUsername;
            this.totalApplyCount = totalApplyCount;
            this.passCount = passCount;
            this.rejectCount = rejectCount;
        }

        public String getApplicantUsername() { return applicantUsername; }
        public long getTotalApplyCount() { return totalApplyCount; }
        public long getPassCount() { return passCount; }
        public long getRejectCount() { return rejectCount; }

        @Override
        public String toString() {
            return applicantUsername + "：总数=" + totalApplyCount
                    + "，通过=" + passCount + "，驳回=" + rejectCount;
        }
    }

    public static List<ReserveRecord> sampleRecords() {
        return Arrays.asList(
                new ReserveRecord("a1", "R1", "alice", ReserveStatus.PASS),
                new ReserveRecord("a2", "R1", "alice", ReserveStatus.PENDING),
                new ReserveRecord("a3", "R1", "bob", ReserveStatus.REJECT),
                new ReserveRecord("a4", "R1", "bob", ReserveStatus.CANCEL),
                new ReserveRecord("b1", "R2", "alice", ReserveStatus.PASS),
                new ReserveRecord("b2", "R2", "bob", ReserveStatus.PASS),
                new ReserveRecord("b3", "R2", "bob", ReserveStatus.PENDING),
                new ReserveRecord("c1", "R3", "alice", ReserveStatus.PASS),
                new ReserveRecord("d1", "R4", "bob", ReserveStatus.REJECT));
    }

    public static List<CampusResource> sampleResources() {
        return Arrays.asList(
                new CampusResource("R1", "一号教室"),
                new CampusResource("R2", "实验室"),
                new CampusResource("R3", "投影仪"),
                new CampusResource("R5", "未使用资源"));
    }

    // 输入一组记录，输出“状态 -> 数量”；未出现的状态没有对应键。
    public static Map<ReserveStatus, Long> countByStatus(List<ReserveRecord> records) {
        return records.stream().collect(Collectors.groupingBy(
                ReserveRecord::getStatus, Collectors.counting()));
    }

    public static List<ResourceStatDTO> resourceStats(List<ReserveRecord> records,
            List<CampusResource> resources) {
        Map<String, List<ReserveRecord>> grouped = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId));

        // entry 是一组：key 是资源编号，value 是该资源的预约记录列表。
        return grouped.entrySet().stream()
                .map(entry -> {
                    String resourceId = entry.getKey();
                    List<ReserveRecord> group = entry.getValue();
                    Map<ReserveStatus, Long> counts = countByStatus(group);
                    long total = group.size();
                    long passed = counts.getOrDefault(ReserveStatus.PASS, 0L);
                    String resourceName = resources.stream()
                            .filter(resource -> resourceId.equals(resource.getId()))
                            .findFirst()
                            .map(CampusResource::getName)
                            .orElse("资源已删除");
                    double rate = total == 0 ? 0.0 : (double) passed / total;
                    return new ResourceStatDTO(resourceId, resourceName, total, passed,
                            counts.getOrDefault(ReserveStatus.REJECT, 0L),
                            counts.getOrDefault(ReserveStatus.CANCEL, 0L), rate);
                })
                .sorted(Comparator.comparing(ResourceStatDTO::getResourceId))
                .collect(Collectors.toList());
    }

    public static List<ResourceStatDTO> hotResources(List<ResourceStatDTO> statistics,
            int topN) {
        if (topN <= 0) {
            throw new IllegalArgumentException("TopN 必须为正整数。");
        }
        return statistics.stream()
                .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount)
                        .reversed().thenComparing(ResourceStatDTO::getResourceId))
                .limit(topN)
                .collect(Collectors.toList());
    }

    public static List<UserReserveStatDTO> userStats(List<ReserveRecord> records) {
        Map<String, List<ReserveRecord>> grouped = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername));
        return grouped.entrySet().stream()
                .map(entry -> {
                    Map<ReserveStatus, Long> counts = countByStatus(entry.getValue());
                    return new UserReserveStatDTO(entry.getKey(), entry.getValue().size(),
                            counts.getOrDefault(ReserveStatus.PASS, 0L),
                            counts.getOrDefault(ReserveStatus.REJECT, 0L));
                })
                .sorted(Comparator.comparing(UserReserveStatDTO::getApplicantUsername))
                .collect(Collectors.toList());
    }

    public static Map<ReserveStatus, Long> statusSummary(List<ReserveRecord> records) {
        Map<ReserveStatus, Long> counts = countByStatus(records);
        // 从全部枚举值出发，补齐缺失状态；LinkedHashMap 保留枚举声明顺序。
        return Arrays.stream(ReserveStatus.values()).collect(Collectors.toMap(
                status -> status,
                status -> counts.getOrDefault(status, 0L),
                (left, right) -> left,
                LinkedHashMap::new));
    }

    public static void main(String[] args) {
        List<ReserveRecord> records = sampleRecords();
        List<CampusResource> resources = sampleResources();
        List<String> before = snapshot(records);

        Predicate<ReserveRecord> isPassed = record -> record.getStatus() == ReserveStatus.PASS;
        Function<ReserveRecord, String> recordId = ReserveRecord::getRecordId;
        System.out.println("Lambda 是规则：第一条是否通过 = " + isPassed.test(records.get(0)));
        System.out.println("Function 转换一个值：第一条编号 = " + recordId.apply(records.get(0)));
        List<String> passedIds = records.stream().filter(isPassed).map(recordId)
                .collect(Collectors.toList());
        System.out.println("筛选通过记录，再取编号：" + passedIds);

        List<ResourceStatDTO> statistics = resourceStats(records, resources);
        System.out.println("资源统计：");
        statistics.forEach(System.out::println);
        System.out.println("热门资源 Top2：");
        hotResources(statistics, 2).forEach(System.out::println);
        System.out.println("用户统计：");
        userStats(records).forEach(System.out::println);
        System.out.println("全局状态：" + statusSummary(records));

        verify(records, resources, statistics, passedIds, before);
        System.out.println("全部教学自检通过：" + checks + " 项。");
    }

    // 以下检查帮助你修改示例后获得反馈；不是正式项目的测试。
    private static int checks;

    private static void verify(List<ReserveRecord> records, List<CampusResource> resources,
            List<ResourceStatDTO> stats, List<String> passedIds, List<String> before) {
        check(passedIds.equals(Arrays.asList("a1", "b1", "b2", "c1")), "通过记录编号");
        check(ids(stats).equals(Arrays.asList("R1", "R2", "R3", "R4")), "资源分组及零预约资源");
        ResourceStatDTO first = stats.get(0);
        check(first.getTotalApplyCount() == 4 && first.getPassCount() == 1
                && first.getRejectCount() == 1 && first.getCancelCount() == 1, "R1 四状态计数");
        check(first.getPassRate() == 0.25, "R1 避免整数除法");
        check(stats.get(1).getTotalApplyCount() == 3 && stats.get(1).getPassCount() == 2
                && stats.get(1).getRejectCount() == 0 && stats.get(1).getCancelCount() == 0,
                "R2 缺失状态计零");
        check(Math.abs(stats.get(1).getPassRate() - 2.0 / 3) < 1e-12, "R2 小数通过率");
        check(stats.get(2).getTotalApplyCount() == 1 && stats.get(2).getPassRate() == 1.0,
                "R3 通过率");
        check(stats.get(3).getResourceName().equals("资源已删除")
                && stats.get(3).getTotalApplyCount() == 1 && stats.get(3).getRejectCount() == 1
                && stats.get(3).getPassRate() == 0.0, "R4 删除资源仍保留历史统计");
        check(ids(hotResources(stats, 2)).equals(Arrays.asList("R2", "R1")), "Top2 及并列规则");
        check(ids(hotResources(stats, 10)).equals(Arrays.asList("R2", "R1", "R3", "R4")),
                "Top10 包含零通过数分组");
        List<ResourceStatDTO> shuffled = Arrays.asList(stats.get(2), stats.get(3),
                stats.get(0), stats.get(1));
        check(ids(hotResources(shuffled, 2)).equals(Arrays.asList("R2", "R1")),
                "乱序输入也必须先排序再截断");
        expectBadTopN(stats, 0);
        expectBadTopN(stats, -1);
        List<UserReserveStatDTO> users = userStats(records);
        check(users.size() == 2 && users.get(0).getApplicantUsername().equals("alice")
                && users.get(0).getTotalApplyCount() == 4 && users.get(0).getPassCount() == 3
                && users.get(0).getRejectCount() == 0, "alice 用户统计");
        check(users.get(1).getApplicantUsername().equals("bob")
                && users.get(1).getTotalApplyCount() == 5 && users.get(1).getPassCount() == 1
                && users.get(1).getRejectCount() == 2, "bob 用户统计");
        check(statusSummary(records).toString().equals("{PENDING=2, PASS=4, REJECT=2, CANCEL=1}"),
                "全局统计与顺序");

        List<ReserveRecord> empty = Collections.emptyList();
        check(resourceStats(empty, resources).isEmpty(), "空资源统计");
        check(userStats(empty).isEmpty(), "空用户统计");
        check(hotResources(resourceStats(empty, resources), 2).isEmpty(), "空排行榜");
        check(statusSummary(empty).toString().equals("{PENDING=0, PASS=0, REJECT=0, CANCEL=0}"),
                "空集合四状态补零");
        List<ReserveRecord> sparse = Collections.singletonList(records.get(1));
        check(statusSummary(sparse).toString().equals("{PENDING=1, PASS=0, REJECT=0, CANCEL=0}"),
                "仅待审核时四状态补零");
        check(resourceStats(sparse, resources).get(0).getPassRate() == 0.0, "无通过记录的通过率");

        // 模拟 a1 从已通过变成已取消：构造新数据，保留原始练习数据。
        List<ReserveRecord> changed = records.stream()
                .map(record -> record.getRecordId().equals("a1")
                        ? new ReserveRecord(record.getRecordId(), record.getResourceId(),
                                record.getApplicantUsername(), ReserveStatus.CANCEL)
                        : record)
                .collect(Collectors.toList());
        List<ResourceStatDTO> changedStats = resourceStats(changed, resources);
        ResourceStatDTO changedR1 = changedStats.get(0);
        check(changedR1.getTotalApplyCount() == 4 && changedR1.getPassCount() == 0
                && changedR1.getCancelCount() == 2 && changedR1.getPassRate() == 0.0,
                "a1 取消后资源统计按当前状态重算");
        Map<ReserveStatus, Long> changedSummary = statusSummary(changed);
        check(changedSummary.get(ReserveStatus.PASS) == 3L
                && changedSummary.get(ReserveStatus.CANCEL) == 2L
                && userStats(changed).get(0).getPassCount() == 2,
                "a1 取消后全局与 alice 的通过数同步减少");
        check(ids(hotResources(changedStats, 2)).equals(Arrays.asList("R2", "R3"))
                && countByStatus(records).get(ReserveStatus.PASS) == 4L,
                "重新计算排行榜且原始练习数据仍有四条通过记录");
        check(snapshot(records).equals(before), "查询后原记录与顺序不变");
        check(ids(stats).equals(Arrays.asList("R1", "R2", "R3", "R4")), "排行榜未重排输入列表");
    }

    private static List<String> ids(List<ResourceStatDTO> stats) {
        return stats.stream().map(ResourceStatDTO::getResourceId).collect(Collectors.toList());
    }

    private static List<String> snapshot(List<ReserveRecord> records) {
        return records.stream().map(record -> record.getRecordId() + ":" + record.getResourceId()
                + ":" + record.getApplicantUsername() + ":" + record.getStatus())
                .collect(Collectors.toList());
    }

    private static void expectBadTopN(List<ResourceStatDTO> stats, int topN) {
        try {
            hotResources(stats, topN);
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().equals("TopN 必须为正整数。"), "非法 TopN " + topN);
            return;
        }
        throw new AssertionError("非法 TopN 应拒绝：" + topN);
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("自检失败：" + label);
        }
        checks++;
    }
}
