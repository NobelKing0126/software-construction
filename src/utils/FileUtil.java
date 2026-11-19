package utils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class FileUtil {
    private static final char SEPARATOR = '|';

    private FileUtil() {
    }

    public static List<String[]> readRecords(String fileName) throws IOException {
        Path file = Paths.get(fileName);
        if (!Files.exists(file)) {
            Files.createFile(file);
        }
        List<String[]> records = new ArrayList<String[]>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                records.add(splitRecord(line));
            }
        }
        return records;
    }

    public static void writeRecords(String fileName, List<String[]> records) throws IOException {
        Path target = Paths.get(fileName).toAbsolutePath();
        // 原子替换也必须尊重目标文件的只读属性。
        if (Files.exists(target) && !Files.isWritable(target)) {
            throw new AccessDeniedException(target.toString());
        }
        Path temporary = Files.createTempFile(target.getParent(), target.getFileName() + ".", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                for (String[] fields : records) {
                    writeRecord(writer, fields);
                }
            }
            // 不支持原子移动时直接失败，不能退回会破坏原文件的覆盖写入。
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    private static void writeRecord(BufferedWriter writer, String... fields) throws IOException {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                writer.write(SEPARATOR);
            }
            writer.write(escape(fields[i]));
        }
        writer.newLine();
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\\') {
                escaped.append("\\\\");
            } else if (character == SEPARATOR) {
                escaped.append('\\').append(SEPARATOR);
            } else if (character == '\r') {
                escaped.append("\\r");
            } else if (character == '\n') {
                escaped.append("\\n");
            } else {
                escaped.append(character);
            }
        }
        return escaped.toString();
    }

    private static String[] splitRecord(String line) throws IOException {
        List<String> fields = new ArrayList<String>();
        StringBuilder field = new StringBuilder();
        boolean escaped = false;

        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (escaped) {
                if (character == 'r') {
                    field.append('\r');
                } else if (character == 'n') {
                    field.append('\n');
                } else if (character == SEPARATOR || character == '\\') {
                    field.append(character);
                } else {
                    throw new IOException("数据文件转义格式错误。");
                }
                escaped = false;
            } else if (character == '\\') {
                escaped = true;
            } else if (character == SEPARATOR) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(character);
            }
        }

        if (escaped) {
            throw new IOException("数据文件转义格式错误。");
        }
        fields.add(field.toString());
        return fields.toArray(new String[fields.size()]);
    }
}
