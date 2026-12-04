import common.BusinessException;
import common.PermissionDeniedException;
import common.Result;
import controller.ReserveController;
import dao.DaoFactory;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import entity.UserReserveStatDTO;
import enums.ReserveStatus;
import enums.UserRole;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import service.ReserveRecordService;
import service.ServiceFactory;

/** Standalone task 14 checks. Compile and run with an actual JDK 8. */
public final class Task14StatsCheck {
    private static final User ADMIN = new User("admin", "admin123", UserRole.ADMIN,
            LocalDateTime.of(2026, 1, 1, 0, 0));
    private static final User STUDENT = new User("alice", "alice123", UserRole.STUDENT,
            LocalDateTime.of(2026, 1, 1, 0, 0));
    private static ReserveRecordService service;
    private static ReserveController controller;
    private static int assertionCount;

    public static void main(String[] args) throws Exception {
        check(Files.exists(Paths.get(".task14-fixture")),
                "Use verify_task14.py; do not run against the project's live data.");
        Map<String, byte[]> before = new LinkedHashMap<String, byte[]>();
        for (String name : Arrays.asList("user.txt", "resource.txt", "reserve.txt")) {
            before.put(name, Files.readAllBytes(Paths.get(name)));
        }
        service = ServiceFactory.getReserveRecordService();
        controller = new ReserveController();
        String scenario = args[0];
        if ("mixed".equals(scenario)) mixed();
        else if ("empty".equals(scenario)) empty();
        else if ("sparse".equals(scenario)) sparse();
        else if ("permissions".equals(scenario)) permissions();
        else if ("dynamic".equals(scenario)) dynamic();
        else throw new AssertionError("Unknown scenario: " + scenario);
        for (Map.Entry<String, byte[]> entry : before.entrySet()) {
            check(Arrays.equals(entry.getValue(), Files.readAllBytes(Paths.get(entry.getKey()))),
                    "Statistics modified " + entry.getKey());
        }
        System.out.println("PASS " + scenario + ": " + assertionCount
                + " assertions (including byte-for-byte unchanged files)");
    }

    private static void mixed() {
        List<ResourceStatDTO> stats = data(service.queryResourceStats(ADMIN));
        check(ids(stats).equals(Arrays.asList("rA", "rB", "rC", "rGone")),
                "Group by recorded resource id, omit unused resource, sort by id");
        resource(stats.get(0), "rA", "RoomAlpha", 4, 1, 1, 1, 0.25);
        resource(stats.get(1), "rB", "RoomBeta", 3, 2, 0, 0, 2.0 / 3.0);
        resource(stats.get(2), "rC", "RoomGamma", 1, 1, 0, 0, 1.0);
        resource(stats.get(3), "rGone", "资源已删除", 1, 0, 1, 0, 0.0);
        check(ids(data(service.queryHotResources(ADMIN, 1))).equals(Arrays.asList("rB")), "Top 1");
        check(ids(data(service.queryHotResources(ADMIN, 2))).equals(Arrays.asList("rB", "rA")), "Top 2");
        check(ids(data(service.queryHotResources(ADMIN, 99)))
                .equals(Arrays.asList("rB", "rA", "rC", "rGone")), "Top N > size; tie uses id");
        expectBusiness(() -> service.queryHotResources(ADMIN, 0));
        expectBusiness(() -> service.queryHotResources(ADMIN, -1));
        List<UserReserveStatDTO> users = data(service.queryUserStats(ADMIN));
        check(users.size() == 2, "User group count");
        user(users.get(0), "alice", 4, 3, 0);
        user(users.get(1), "bob", 5, 1, 2);
        summary(data(service.queryStatusSummary(ADMIN)), 2, 4, 2, 1);
        check(data(controller.queryResourceStats(ADMIN)).size() == 4, "Controller resource success");
        check(ids(data(controller.queryHotResources(ADMIN, 1))).equals(Arrays.asList("rB")),
                "Controller hot resources success");
        check(data(controller.queryUserStats(ADMIN)).size() == 2, "Controller user success");
        summary(data(controller.queryStatusSummary(ADMIN)), 2, 4, 2, 1);
        failure(controller.queryHotResources(ADMIN, 0));
        failure(controller.queryHotResources(ADMIN, -1));
    }

    private static void empty() {
        check(data(service.queryResourceStats(ADMIN)).isEmpty(), "Empty resource stats");
        check(data(service.queryHotResources(ADMIN, 3)).isEmpty(), "Empty Top N");
        check(data(service.queryUserStats(ADMIN)).isEmpty(), "Empty user stats");
        summary(data(service.queryStatusSummary(ADMIN)), 0, 0, 0, 0);
        expectBusiness(() -> service.queryHotResources(ADMIN, 0));
    }

    private static void sparse() {
        List<ResourceStatDTO> stats = data(service.queryResourceStats(ADMIN));
        check(stats.size() == 1, "Only one recorded resource");
        resource(stats.get(0), "rA", "RoomAlpha", 1, 0, 0, 0, 0.0);
        summary(data(service.queryStatusSummary(ADMIN)), 1, 0, 0, 0);
        List<UserReserveStatDTO> users = data(service.queryUserStats(ADMIN));
        check(users.size() == 1, "Only one recorded applicant");
        user(users.get(0), "alice", 1, 0, 0);
    }

    private static void permissions() {
        for (User denied : Arrays.asList(STUDENT, (User) null)) {
            expectPermission(() -> service.queryResourceStats(denied));
            expectPermission(() -> service.queryHotResources(denied, 2));
            expectPermission(() -> service.queryUserStats(denied));
            expectPermission(() -> service.queryStatusSummary(denied));
            // Authorization must run before Top N argument validation.
            expectPermission(() -> service.queryHotResources(denied, 0));
            failure(controller.queryResourceStats(denied));
            failure(controller.queryHotResources(denied, 2));
            failure(controller.queryUserStats(denied));
            failure(controller.queryStatusSummary(denied));
        }
    }

    private static void dynamic() {
        summary(data(service.queryStatusSummary(ADMIN)), 2, 4, 2, 1);
        DaoFactory.getReserveRecordDao().findById("b3").setStatus(ReserveStatus.PASS);
        DaoFactory.getResourceDao().findById("rB").setName("RenamedBeta");
        resource(data(service.queryHotResources(ADMIN, 1)).get(0),
                "rB", "RenamedBeta", 3, 3, 0, 0, 1.0);
        summary(data(service.queryStatusSummary(ADMIN)), 1, 5, 2, 1);
        user(data(service.queryUserStats(ADMIN)).get(1), "bob", 5, 2, 2);
        DaoFactory.getReserveRecordDao().findById("b1").setStatus(ReserveStatus.CANCEL);
        summary(data(service.queryStatusSummary(ADMIN)), 1, 4, 2, 2);
        resource(data(service.queryHotResources(ADMIN, 1)).get(0),
                "rB", "RenamedBeta", 3, 2, 0, 1, 2.0 / 3.0);
        LocalDateTime start = LocalDateTime.of(2099, 1, 2, 10, 0);
        DaoFactory.getReserveRecordDao().add(new ReserveRecord("newPending", "rUnused", "alice",
                start.minusDays(1), start, start.plusHours(1), ReserveStatus.PENDING, ""));
        check(data(service.queryResourceStats(ADMIN)).size() == 5, "New record visible without restart");
        summary(data(service.queryStatusSummary(ADMIN)), 2, 4, 2, 2);
        user(data(service.queryUserStats(ADMIN)).get(0), "alice", 5, 2, 0);
        // Intentionally no save(): statistics must read current DAO memory, never persist it.
    }

    private static List<String> ids(List<ResourceStatDTO> stats) {
        return stats.stream().map(ResourceStatDTO::getResourceId).collect(Collectors.toList());
    }

    private static void resource(ResourceStatDTO dto, String id, String name, long total,
            long pass, long reject, long cancel, double rate) {
        check(id.equals(dto.getResourceId()) && name.equals(dto.getResourceName()), "Resource identity " + id);
        check(dto.getTotalApplyCount() == total && dto.getPassCount() == pass
                && dto.getRejectCount() == reject && dto.getCancelCount() == cancel,
                "Resource counts " + id);
        check(Math.abs(dto.getPassRate() - rate) < 1e-12, "Floating point pass rate " + id);
    }

    private static void user(UserReserveStatDTO dto, String name, long total, long pass, long reject) {
        check(name.equals(dto.getApplicantUsername()) && dto.getTotalApplyCount() == total
                && dto.getPassCount() == pass && dto.getRejectCount() == reject, "User counts " + name);
    }

    private static void summary(Map<ReserveStatus, Long> counts, long pending, long pass,
            long reject, long cancel) {
        check(counts.size() == 4, "All four statuses must exist, including zeros");
        check(Long.valueOf(pending).equals(counts.get(ReserveStatus.PENDING)), "PENDING count");
        check(Long.valueOf(pass).equals(counts.get(ReserveStatus.PASS)), "PASS count");
        check(Long.valueOf(reject).equals(counts.get(ReserveStatus.REJECT)), "REJECT count");
        check(Long.valueOf(cancel).equals(counts.get(ReserveStatus.CANCEL)), "CANCEL count");
    }

    private static <T> T data(Result<T> result) {
        check(result.isSuccess() && result.getData() != null, "Expected successful non-null data: " + result.getMsg());
        return result.getData();
    }

    private static void failure(Result<?> result) {
        check(!result.isSuccess() && result.getData() == null && result.getMsg() != null
                && !result.getMsg().isEmpty(), "Controller must return failure without data");
    }

    private static void expectBusiness(Runnable action) {
        try { action.run(); }
        catch (BusinessException expected) { return; }
        throw new AssertionError("Expected BusinessException for invalid Top N");
    }

    private static void expectPermission(Runnable action) {
        try { action.run(); }
        catch (PermissionDeniedException expected) { return; }
        throw new AssertionError("Expected PermissionDeniedException before data/argument handling");
    }

    private static void check(boolean condition, String message) {
        assertionCount++;
        if (!condition) throw new AssertionError(message);
    }
}
