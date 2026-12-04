package view;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;

import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ResourceStatus;
import common.BusinessException;
import common.InvalidResourceStatusException;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class ConsoleInput {
    private static final DateTimeFormatter RESERVE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readText(String prompt) {
        return readRaw(prompt).trim();
    }

    public String readPassword(String prompt) {
        return readRaw(prompt);
    }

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
            return LocalDateTime.parse(value, RESERVE_TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new BusinessException("时间格式错误，请使用 yyyy-MM-dd HH:mm，并输入有效日期和时间。");
        }
    }

    ResourceStatus readResourceStatus(String prompt) {
        String value = readText(prompt);
        try {
            return ResourceStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new InvalidResourceStatusException("资源状态无效，请输入 AVAILABLE、OCCUPIED 或 DISABLED。");
        }
    }

    AuditDecision readAuditDecision(String prompt) {
        String value = readText(prompt);
        if ("1".equals(value)) {
            return AuditDecision.APPROVE;
        }
        if ("2".equals(value)) {
            return AuditDecision.REJECT;
        }
        throw new BusinessException("审核选项无效，请输入 1 或 2。");
    }

    ReserveQueryField readReserveQueryField(String prompt) {
        String value = readText(prompt);
        if ("1".equals(value)) {
            return ReserveQueryField.RESOURCE_ID;
        }
        if ("2".equals(value)) {
            return ReserveQueryField.APPLICANT;
        }
        if ("3".equals(value)) {
            return ReserveQueryField.STATUS;
        }
        throw new BusinessException("查询条件无效，请输入 1、2 或 3。");
    }

    static final class EndOfInputException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
