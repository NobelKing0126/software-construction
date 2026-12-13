package view;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.function.Function;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ResourceStatus;
import common.exception.BusinessException;
import common.exception.InvalidResourceStatusException;
import utils.TextUtil;
// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class ConsoleInput {
    private final Scanner scanner;
    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }
    public String readText(String prompt) { return readRaw(prompt).trim(); }
    public String readPassword(String prompt) { return readRaw(prompt); }
    String readRaw(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine();
    }
    LocalDateTime readReserveTime(String prompt) {
        String value = readText(prompt);
        try {
            return TextUtil.parseDateTime(value);
        } catch (DateTimeParseException e) {
            throw new BusinessException("时间格式错误，请使用 yyyy-MM-dd HH:mm，并输入有效日期和时间。");
        }
    }
    ResourceStatus readResourceStatus(String prompt) {
        String value = readText(prompt);
        try {
            return ResourceStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new InvalidResourceStatusException("资源状态无效，请输入 "
                    + statusOptions() + "。");
        }
    }
    AuditDecision readAuditDecision(String prompt) {
        return readEnumChoice(prompt, AuditDecision.class, AuditDecision::getLabel);
    }
    ReserveQueryField readReserveQueryField(String prompt) {
        return readEnumChoice(prompt, ReserveQueryField.class, ReserveQueryField::getLabel);
    }
    private <E extends Enum<E>> E readEnumChoice(String title, Class<E> type,
            Function<E, String> labels) {
        E[] values = type.getEnumConstants();
        StringBuilder prompt = new StringBuilder(title).append('（');
        for (int i = 0; i < values.length; i++) {
            prompt.append(i == 0 ? "" : "  ").append(i + 1).append(". ")
                    .append(labels.apply(values[i]));
        }
        String value = readText(prompt.append("）：").toString());
        try {
            int index = Integer.parseInt(value);
            if (index >= 1 && index <= values.length) {
                return values[index - 1];
            }
        } catch (NumberFormatException ignored) {
            // The common invalid-choice message below is intentionally input-neutral.
        }
        throw new BusinessException(title + "无效，请输入 1~" + values.length + "。");
    }
    private static String statusOptions() {
        StringBuilder options = new StringBuilder();
        for (ResourceStatus status : ResourceStatus.values()) {
            options.append(options.length() == 0 ? "" : "、").append(status.name());
        }
        return options.toString();
    }
    static final class EndOfInputException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
