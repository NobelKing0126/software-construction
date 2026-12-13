import dao.DaoFactory;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;
import enums.ReserveStatus;
import service.ServiceFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.DirectoryStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import common.Result;

/** Standalone Java 8 regression scenarios; the runner supplies an isolated cwd. */
public final class RegressionDriver {
    private interface Action { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("restart")) {
            check(read("snapshot.txt").equals(snapshot()), "persisted data differs after a fresh JVM restart");
            System.out.println("PASS restart");
            return;
        }
        seed();
        String scenario = args[0];
        if (scenario.equals("register-rollback")) registerRollback();
        else if (scenario.equals("resource-add-rollback")) resourceRollback("add");
        else if (scenario.equals("resource-modify-rollback")) resourceRollback("modify");
        else if (scenario.equals("resource-delete-rollback")) resourceRollback("delete");
        else if (scenario.equals("users")) users();
        else if (scenario.equals("resources")) resources();
        else if (scenario.equals("permissions")) permissions();
        else if (scenario.equals("reservations")) reservations();
        else if (scenario.equals("history")) history();
        else if (scenario.equals("escaping")) escaping();
        else if (scenario.equals("dao-contracts")) daoContracts();
        else if (scenario.equals("null-validation")) nullValidation();
        else if (scenario.equals("data-access-cause")) dataAccessCause();
        else if (scenario.equals("dao-partial-save")) partialSave();
        else if (scenario.equals("dao-replace-failure")) replaceFailure();
        else if (scenario.equals("readonly-delete-rollback")) readonlyDelete();
        else if (scenario.startsWith("reserve-") && scenario.endsWith("-rollback")) reserveRollback(scenario);
        else throw new AssertionError("Unknown scenario: " + scenario);
        write("snapshot.txt", snapshot());
        System.out.println("PASS " + scenario);
    }

    private static void seed() throws Exception {
        write("user.txt", "admin|admin123|admin|2026-01-01T00:00\nstudent|student123|student|2026-01-01T00:00\nother|other123|student|2026-01-01T00:00\n");
        write("resource.txt", "r2|Room B|classroom|AVAILABLE|B|second\nr1|Room A|classroom|AVAILABLE|A|first\nr3|Closed|lab|DISABLED|C|closed\n");
        write("reserve.txt", "");
    }

    private static void registerRollback() throws Exception {
        final Object service = ServiceFactory.getUserService();
        block("user.txt");
        try {
            expectFailure(() -> call(service, "register", "retry", "secret123"));
            check(DaoFactory.getUserDao().findByUsername("retry") == null,
                    "failed registration remains in DAO and can log in without persistence");
            expectBusiness(() -> call(service, "login", "retry", "secret123"));
        } finally { unblock("user.txt"); }
        success(call(service, "register", "retry", "secret123"));
        success(call(service, "login", "retry", "secret123"));
    }

    private static void resourceRollback(String operation) throws Exception {
        final Object service = ServiceFactory.getResourceService();
        final User admin = login("admin", "admin123");
        final CampusResource before = DaoFactory.getResourceDao().findById("r1");
        final List<CampusResource> originalOrder = DaoFactory.getResourceDao().findAll();
        block("resource.txt");
        try {
            expectFailure(() -> mutateResource(service, admin, operation));
            if (operation.equals("add")) {
                check(DaoFactory.getResourceDao().findAll().size() == 3,
                        "failed resource addition remains in DAO");
            } else {
                check(DaoFactory.getResourceDao().findById("r1") == before,
                        "failed resource deletion removed the original DAO entity");
                check(DaoFactory.getResourceDao().findAll().equals(originalOrder),
                        "failed resource deletion changed DAO order");
                check("Room A".equals(before.getName()) && "classroom".equals(before.getType())
                        && "A".equals(before.getLocation()) && "AVAILABLE".equals(before.getStatus().toString()),
                        "failed resource modification changed DAO fields");
            }
        } finally { unblock("resource.txt"); }
        success(mutateResource(service, admin, operation));
    }

    private static void users() throws Exception {
        Object users = ServiceFactory.getUserService();
        User registered = (User) success(call(users, "register", "new-student", "password"));
        check("new-student".equals(registered.getUsername()), "registration username changed");
        check("student".equals(roleCode(registered)), "registration did not assign student role");
        check(registered.getRegisterTime() != null, "registration time missing");
        check(success(call(users, "login", "new-student", "password")) == registered, "login identity changed");
        expectBusiness(() -> call(users, "register", "new-student", "password"));
        expectBusiness(() -> call(users, "register", "short", "12345"));
        expectBusiness(() -> call(users, "register", "  ", "password"));
        expectBusiness(() -> call(users, "login", "absent", "password"));
        expectBusiness(() -> call(users, "login", "new-student", "incorrect"));
        expectBusiness(() -> call(users, "login", "new-student", ""));
    }

    private static void resources() throws Exception {
        Object service = ServiceFactory.getResourceService();
        User admin = login("admin", "admin123");
        User student = login("student", "student123");
        List<?> all = list(call(service, "queryAllResources", admin));
        check(ids(all).equals(Arrays.asList("r1", "r2", "r3")), "resource query is not sorted by id");
        check(ids(list(call(service, "queryAvailableResources", student))).equals(Arrays.asList("r1", "r2")), "available filter incorrect");
        check(list(call(service, "queryResourcesByName", admin, "Room")).size() == 2, "name query incorrect");
        check(!((Result<?>) call(service, "queryResourceById", student, "r3")).isSuccess(), "student can query disabled resource by id");
        check(list(call(service, "queryResourcesByName", student, "Closed")).isEmpty(), "student can query disabled resource by name");
        check(!((Result<?>) call(service, "queryResourceById", admin, "missing")).isSuccess(), "missing resource returned success");
        CampusResource added = (CampusResource) success(call(service, "addResource", admin, "New room", "lab", "D", "description"));
        check(added.getId() != null && !added.getId().isEmpty(), "resource id missing");
        check("AVAILABLE".equals(added.getStatus().toString()), "new resource status incorrect");
        success(call(service, "modifyResource", admin, added.getId(), "Renamed", "room", "E", "DISABLED"));
        check("Renamed".equals(added.getName()) && "E".equals(added.getLocation()), "resource modification not applied");
        success(call(service, "deleteResource", admin, added.getId()));
        check(DaoFactory.getResourceDao().findById(added.getId()) == null, "resource deletion not applied");
        expectBusiness(() -> call(service, "modifyResource", admin, "missing", "Name", "lab", "D", "AVAILABLE"));
        expectBusiness(() -> call(service, "deleteResource", admin, "missing"));
        expectBusiness(() -> call(service, "addResource", admin, "", "lab", "D", ""));
    }

    private static void permissions() throws Exception {
        Object resources = ServiceFactory.getResourceService();
        Object reserves = ServiceFactory.getReserveRecordService();
        User admin = login("admin", "admin123");
        User student = login("student", "student123");
        expectBusiness(() -> call(resources, "addResource", student, "Denied", "lab", "D", ""));
        expectBusiness(() -> call(resources, "modifyResource", student, "r1", "Denied", "lab", "D", "AVAILABLE"));
        expectBusiness(() -> call(resources, "deleteResource", student, "r1"));
        expectBusiness(() -> call(resources, "queryAllResources", student));
        expectBusiness(() -> call(resources, "queryAvailableResources", admin));
        expectBusiness(() -> call(reserves, "queryAllReserves", student));
        expectBusiness(() -> call(reserves, "queryPendingReserves", student));
        expectBusiness(() -> call(reserves, "queryReserves", student, "1", "r1"));
        expectBusiness(() -> call(reserves, "auditReserve", student, "missing", "1", ""));
        expectBusiness(() -> call(reserves, "queryMyReserves", admin));
        expectBusiness(() -> call(reserves, "cancelReserve", admin, "missing"));
        expectBusiness(() -> call(reserves, "submitReserve", admin, "r1", time(10), time(11), ""));
    }

    private static void reservations() throws Exception {
        Object service = ServiceFactory.getReserveRecordService();
        Object resources = ServiceFactory.getResourceService();
        User admin = login("admin", "admin123");
        User student = login("student", "student123");
        User other = login("other", "other123");
        ReserveRecord first = submit(student, "r1", 10, 11, "first");
        ReserveRecord overlap = submit(other, "r1", 10, 12, "overlap");
        ReserveRecord adjacent = submit(student, "r1", 11, 12, "adjacent");
        check(first.getStatus() == ReserveStatus.PENDING && first.getAuditTime() == null, "submission audit fields incorrect");
        check(list(call(service, "queryPendingReserves", admin)).size() == 3, "pending query lost records");
        check(list(call(service, "queryMyReserves", student)).size() == 2, "personal query includes other applicants");
        success(call(service, "auditReserve", admin, first.getRecordId(), "1", ""));
        check(first.getStatus() == ReserveStatus.PASS && first.getAuditTime() != null && first.getRejectReason().isEmpty(), "approve audit fields incorrect");
        check("OCCUPIED".equals(DaoFactory.getResourceDao().findById("r1").getStatus().toString()), "approval did not occupy resource");
        expectBusiness(() -> call(service, "auditReserve", admin, overlap.getRecordId(), "1", ""));
        expectBusiness(() -> submit(student, "r1", 10, 11, "conflict"));
        expectBusiness(() -> call(resources, "deleteResource", admin, "r1"));
        expectBusiness(() -> call(resources, "modifyResource", admin, "r1", "Room A", "classroom", "A", "AVAILABLE"));
        success(call(service, "auditReserve", admin, adjacent.getRecordId(), "1", ""));
        check(list(call(service, "queryReserves", admin, "1", "r1")).size() == 3, "resource query incorrect");
        check(list(call(service, "queryReserves", admin, "2", "student")).size() == 2, "applicant query incorrect");
        check(list(call(service, "queryReserves", admin, "3", "PASS")).size() == 2, "status query incorrect");
        expectBusiness(() -> call(service, "cancelReserve", other, first.getRecordId()));
        LocalDateTime audited = first.getAuditTime();
        success(call(service, "cancelReserve", student, first.getRecordId()));
        check(first.getStatus() == ReserveStatus.CANCEL && audited.equals(first.getAuditTime()), "cancel discarded audit history");
        check("OCCUPIED".equals(DaoFactory.getResourceDao().findById("r1").getStatus().toString()), "cancel released resource with another PASS");
        success(call(service, "cancelReserve", student, adjacent.getRecordId()));
        check("AVAILABLE".equals(DaoFactory.getResourceDao().findById("r1").getStatus().toString()), "last PASS cancellation did not release resource");
        expectBusiness(() -> call(service, "auditReserve", admin, overlap.getRecordId(), "2", "  "));
        success(call(service, "auditReserve", admin, overlap.getRecordId(), "2", "schedule conflict"));
        check(overlap.getStatus() == ReserveStatus.REJECT && "schedule conflict".equals(overlap.getRejectReason()) && overlap.getAuditTime() != null, "reject audit fields incorrect");
        expectBusiness(() -> call(service, "cancelReserve", other, overlap.getRecordId()));
        expectBusiness(() -> call(service, "auditReserve", admin, overlap.getRecordId(), "1", ""));
        ReserveRecord pending = submit(student, "r2", 10, 11, "pending cancel");
        success(call(service, "cancelReserve", student, pending.getRecordId()));
        check(pending.getAuditTime() == null && "AVAILABLE".equals(DaoFactory.getResourceDao().findById("r2").getStatus().toString()), "pending cancellation changed audit/resource");
        expectBusiness(() -> call(service, "cancelReserve", student, pending.getRecordId()));
        expectBusiness(() -> submit(student, "missing", 10, 11, ""));
        expectBusiness(() -> submit(student, "r3", 10, 11, ""));
        expectBusiness(() -> submit(student, "r2", 11, 10, ""));
        expectBusiness(() -> call(service, "submitReserve", student, "r2", LocalDateTime.of(2000, 1, 1, 10, 0), LocalDateTime.of(2000, 1, 1, 11, 0), ""));
    }

    private static void reserveRollback(String scenario) throws Exception {
        Object service = ServiceFactory.getReserveRecordService();
        User admin = login("admin", "admin123");
        User student = login("student", "student123");
        if (scenario.equals("reserve-submit-rollback")) {
            ServiceFactory.getReserveRecordService();
            block("reserve.txt");
            try {
                expectFailure(() -> submit(student, "r1", 10, 11, "retry"));
                check(DaoFactory.getReserveRecordDao().findAll().isEmpty(), "failed submission remains in DAO");
            } finally { unblock("reserve.txt"); }
            submit(student, "r1", 10, 11, "retry");
            return;
        }
        ReserveRecord record = submit(student, "r1", 10, 11, "rollback");
        boolean cancel = scenario.contains("cancel");
        boolean reject = scenario.contains("reject");
        if (cancel) success(call(service, "auditReserve", admin, record.getRecordId(), "1", ""));
        ReserveStatus oldStatus = record.getStatus();
        LocalDateTime oldAudit = record.getAuditTime();
        String oldReason = record.getRejectReason();
        String oldResource = DaoFactory.getResourceDao().findById("r1").getStatus().toString();
        String oldDisk = read("reserve.txt");
        String blocked = scenario.contains("resource") ? "resource.txt" : "reserve.txt";
        Action mutation = () -> {
            if (cancel) success(call(service, "cancelReserve", student, record.getRecordId()));
            else success(call(service, "auditReserve", admin, record.getRecordId(), reject ? "2" : "1", reject ? "reason" : ""));
        };
        block(blocked);
        try {
            expectFailure(mutation);
            check(record.getStatus() == oldStatus && java.util.Objects.equals(record.getAuditTime(), oldAudit)
                    && java.util.Objects.equals(record.getRejectReason(), oldReason), "failed reserve mutation did not restore status and audit fields");
            check(oldResource.equals(DaoFactory.getResourceDao().findById("r1").getStatus().toString()), "failed reserve mutation did not restore resource status");
            if (blocked.equals("resource.txt")) check(read("reserve.txt").equals(oldDisk), "reserve compensation did not restore persisted data");
        } finally { unblock(blocked); }
        mutation.run();
    }

    private static void history() throws Exception {
        write("reserve.txt", "old8|r1|student|2026-01-01T09:00|2099-01-01T10:00|2099-01-01T11:00|PASS|legacy\n"
                + "new10|r2|other|2026-01-01T09:00|2099-01-01T10:00|2099-01-01T11:00|REJECT|current|reason|2026-01-02T10:00\n");
        ReserveRecord old = DaoFactory.getReserveRecordDao().findById("old8");
        ReserveRecord current = DaoFactory.getReserveRecordDao().findById("new10");
        check(old != null && old.getStatus() == ReserveStatus.PASS && old.getRejectReason().isEmpty() && old.getAuditTime() == null, "legacy record was altered or invented audit time");
        check(current != null && "reason".equals(current.getRejectReason()) && LocalDateTime.of(2026, 1, 2, 10, 0).equals(current.getAuditTime()), "ten-field audit data changed");
        DaoFactory.getReserveRecordDao().save();
    }

    private static void escaping() throws Exception {
        User admin = login("admin", "admin123");
        String special = "pipe|slash\\line\nreturn\r中文";
        User user = (User) success(call(ServiceFactory.getUserService(), "register", "escaped|user\\name", special));
        success(call(ServiceFactory.getUserService(), "login", user.getUsername(), special));
        CampusResource resource = (CampusResource) success(call(ServiceFactory.getResourceService(), "addResource", admin, special, special, special, special));
        ReserveRecord record = submit(user, resource.getId(), 10, 11, special);
        success(call(ServiceFactory.getReserveRecordService(), "auditReserve", admin, record.getRecordId(), "2", special));
        check(special.equals(record.getRemark()) && special.equals(record.getRejectReason()), "special text changed before persistence");
    }

    private static void daoContracts() throws Exception {
        check(DaoFactory.getUserDao() == DaoFactory.getUserDao(), "user DAO singleton broken");
        check(DaoFactory.getResourceDao() == DaoFactory.getResourceDao(), "resource DAO singleton broken");
        check(DaoFactory.getReserveRecordDao() == DaoFactory.getReserveRecordDao(), "reserve DAO singleton broken");
        check(ServiceFactory.getUserService() == ServiceFactory.getUserService(), "user service singleton broken");
        check(ServiceFactory.getResourceService() == ServiceFactory.getResourceService(), "resource service singleton broken");
        check(ServiceFactory.getReserveRecordService() == ServiceFactory.getReserveRecordService(), "reserve service singleton broken");
        List<CampusResource> resources = DaoFactory.getResourceDao().findAll();
        CampusResource original = resources.get(0);
        resources.clear();
        check(DaoFactory.getResourceDao().findAll().size() == 3, "resource findAll exposed live collection");
        original.setName("shared entity");
        check("shared entity".equals(DaoFactory.getResourceDao().findById(original.getId()).getName()), "resource findAll changed shallow-copy contract");
        DaoFactory.getResourceDao().save();
        ReserveRecord record = submit(login("student", "student123"), "r1", 10, 11, "initial");
        List<ReserveRecord> records = DaoFactory.getReserveRecordDao().findAll();
        check(records.get(0) == record, "reserve findAll changed shallow-copy contract");
        records.clear();
        check(DaoFactory.getReserveRecordDao().findAll().size() == 1, "reserve findAll exposed live collection");
        record.setRemark("shared remark");
        check("shared remark".equals(DaoFactory.getReserveRecordDao().findById(record.getRecordId()).getRemark()), "reserve entities are not shared");
        DaoFactory.getReserveRecordDao().save();
    }

    private static void nullValidation() throws Exception {
        Object resources = ServiceFactory.getResourceService();
        Object reserves = ServiceFactory.getReserveRecordService();
        User admin = login("admin", "admin123");
        User student = login("student", "student123");
        expectBusiness(() -> call(ServiceFactory.getUserService(), "requireResourceAccess", (Object) null));
        expectBusiness(() -> call(resources, "queryResourcesByName", null, "Room"));
        expectBusiness(() -> call(reserves, "queryMyReserves", (Object) null));
        expectBusiness(() -> call(resources, "modifyResource", admin, "r1", "Room A", "classroom", "A", null));
        expectBusiness(() -> call(reserves, "submitReserve", student, "r1", null, time(11), ""));
        expectBusiness(() -> call(reserves, "submitReserve", student, "r1", time(10), null, ""));
        check(DaoFactory.getReserveRecordDao().findAll().isEmpty(), "invalid null submission changed state");
    }

    private static void dataAccessCause() throws Exception {
        Object[] daos = {DaoFactory.getUserDao(), DaoFactory.getResourceDao(), DaoFactory.getReserveRecordDao()};
        String[] files = {"user.txt", "resource.txt", "reserve.txt"};
        for (int i = 0; i < files.length; i++) {
            block(files[i]);
            try {
                try {
                    call(daos[i], "save");
                    throw new AssertionError("Expected DAO save failure");
                } catch (Exception expected) {
                    check(expected instanceof RuntimeException && expected.getClass().getSimpleName().equals("DataAccessException"), "DAO did not expose uniform unchecked DataAccessException");
                    check(expected.getCause() instanceof java.io.IOException, "DAO discarded the original IOException cause");
                }
            } finally { unblock(files[i]); }
            call(daos[i], "save");
        }
    }

    private static void partialSave() throws Exception {
        List<CampusResource> resources = DaoFactory.getResourceDao().findAll();
        byte[] before = Files.readAllBytes(Paths.get("resource.txt"));
        List<String> files = directoryEntries();
        CampusResource second = resources.get(1);
        String description = second.getDescription();
        second.setDescription(null);
        try {
            expectFailure(() -> DaoFactory.getResourceDao().save());
            check(Arrays.equals(before, Files.readAllBytes(Paths.get("resource.txt"))), "failure while serializing the second resource truncated the original file");
            check(files.equals(directoryEntries()), "serialization failure leaked a temporary file");
        } finally { second.setDescription(description); }
        DaoFactory.getResourceDao().save();
    }

    private static void replaceFailure() throws Exception {
        DaoFactory.getResourceDao();
        block("resource.txt");
        Path marker = Paths.get("resource.txt", "keep.txt");
        Files.write(marker, new byte[] {1, 2, 3});
        List<String> files = directoryEntries();
        try {
            expectFailure(() -> DaoFactory.getResourceDao().save());
            check(Arrays.equals(new byte[] {1, 2, 3}, Files.readAllBytes(marker)), "replacement failure changed the existing target directory");
            check(files.equals(directoryEntries()), "replacement failure leaked a temporary file");
        } finally {
            Files.delete(marker);
            unblock("resource.txt");
        }
        DaoFactory.getResourceDao().save();
    }

    private static void readonlyDelete() throws Exception {
        Object service = ServiceFactory.getResourceService();
        User admin = login("admin", "admin123");
        List<CampusResource> original = DaoFactory.getResourceDao().findAll();
        byte[] before = Files.readAllBytes(Paths.get("resource.txt"));
        List<String> files = directoryEntries();
        Files.setAttribute(Paths.get("resource.txt"), "dos:readonly", true);
        try {
            expectFailure(() -> call(service, "deleteResource", admin, "r1"));
            check(Arrays.equals(before, Files.readAllBytes(Paths.get("resource.txt"))), "read-only deletion changed original bytes");
            check(original.equals(DaoFactory.getResourceDao().findAll()), "read-only deletion changed cache contents or order");
            check(files.equals(directoryEntries()), "read-only deletion leaked a temporary file");
        } finally { Files.setAttribute(Paths.get("resource.txt"), "dos:readonly", false); }
        success(call(service, "deleteResource", admin, "r1"));
        check(DaoFactory.getResourceDao().findById("r1") == null, "retry after removing read-only attribute did not delete resource");
    }

    private static List<String> directoryEntries() throws Exception {
        List<String> names = new ArrayList<String>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(Paths.get("."))) {
            for (Path file : files) names.add(file.getFileName().toString());
        }
        Collections.sort(names);
        return names;
    }

    private static ReserveRecord submit(User user, String id, int start, int end, String remark) throws Exception {
        return (ReserveRecord) success(call(ServiceFactory.getReserveRecordService(), "submitReserve", user, id, time(start), time(end), remark));
    }

    private static LocalDateTime time(int hour) { return LocalDateTime.of(2099, 1, 1, hour, 0); }

    private static String roleCode(User user) throws Exception {
        Object role = user.getRole();
        return role instanceof String ? (String) role : (String) call(role, "getCode");
    }

    private static List<?> list(Object result) { return (List<?>) success(result); }

    private static List<String> ids(List<?> resources) {
        List<String> ids = new ArrayList<String>();
        for (Object value : resources) ids.add(((CampusResource) value).getId());
        return ids;
    }

    // Length-prefixed values avoid depending on UI formatting or delimiter escaping.
    private static String snapshot() throws Exception {
        StringBuilder result = new StringBuilder();
        for (String username : Arrays.asList("admin", "student", "other", "retry", "new-student", "escaped|user\\name")) {
            User user = DaoFactory.getUserDao().findByUsername(username);
            if (user != null) append(result, user.getUsername(), user.getPassword(), roleCode(user), user.getRegisterTime());
        }
        for (CampusResource resource : DaoFactory.getResourceDao().findAll()) {
            append(result, resource.getId(), resource.getName(), resource.getType(), resource.getStatus(), resource.getLocation(), resource.getDescription());
        }
        for (ReserveRecord record : DaoFactory.getReserveRecordDao().findAll()) {
            append(result, record.getRecordId(), record.getResourceId(), record.getApplicantUsername(), record.getApplyTime(), record.getReserveStartTime(), record.getReserveEndTime(), record.getStatus(), record.getRemark(), record.getRejectReason(), record.getAuditTime());
        }
        return result.toString();
    }

    private static void append(StringBuilder target, Object... fields) {
        for (Object field : fields) {
            String value = field == null ? "<null>" : field.toString();
            target.append(value.length()).append(':').append(value);
        }
        target.append('\n');
    }

    private static String read(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get(name)), StandardCharsets.UTF_8);
    }

    private static Object mutateResource(Object service, User admin, String operation) throws Exception {
        if (operation.equals("add")) return call(service, "addResource", admin, "Retry room", "lab", "D", "retry");
        if (operation.equals("delete")) return call(service, "deleteResource", admin, "r1");
        return call(service, "modifyResource", admin, "r1", "Changed", "lab", "D", "DISABLED");
    }

    private static User login(String username, String password) throws Exception {
        return (User) success(call(ServiceFactory.getUserService(), "login", username, password));
    }

    // Only parameters that deliberately changed from String to enum are adapted.
    private static Object call(Object target, String name, Object... args) throws Exception {
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterTypes().length != args.length) continue;
            Object[] adapted = args.clone();
            Class<?>[] types = method.getParameterTypes();
            for (int i = 0; i < types.length; i++) {
                if (types[i].isEnum() && adapted[i] instanceof String) {
                    String value = (String) adapted[i];
                    if (name.equals("auditReserve")) value = value.equals("1") ? "APPROVE" : "REJECT";
                    if (name.equals("queryReserves")) value = value.equals("1") ? "RESOURCE_ID" : value.equals("2") ? "APPLICANT" : "STATUS";
                    @SuppressWarnings({"rawtypes", "unchecked"})
                    Object constant = Enum.valueOf((Class) types[i], value);
                    adapted[i] = constant;
                }
            }
            try { return method.invoke(target, adapted); }
            catch (InvocationTargetException e) {
                if (e.getCause() instanceof Exception) throw (Exception) e.getCause();
                throw (Error) e.getCause();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Object success(Object value) {
        Result<?> result = (Result<?>) value;
        check(result.isSuccess(), "Expected success: " + result.getMsg());
        return result.getData();
    }

    private static void expectFailure(Action action) throws Exception {
        try { action.run(); }
        catch (Exception expected) { return; }
        throw new AssertionError("Expected operation to fail");
    }

    private static void expectBusiness(Action action) throws Exception {
        try { action.run(); }
        catch (common.exception.BusinessException expected) { return; }
        throw new AssertionError("Expected a business validation failure");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void write(String name, String value) throws Exception {
        Files.write(Paths.get(name), value.getBytes(StandardCharsets.UTF_8));
    }

    private static void block(String name) throws Exception {
        Files.move(Paths.get(name), Paths.get(name + ".backup"));
        Files.createDirectory(Paths.get(name));
    }

    private static void unblock(String name) throws Exception {
        Files.delete(Paths.get(name));
        Files.move(Paths.get(name + ".backup"), Paths.get(name));
    }
}
