package dao.impl;

import common.DataAccessException;
import dao.OperationLogDao;
import entity.OperationLogRecord;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public class FileOperationLogDao implements OperationLogDao {
    private static final String FILE_NAME = "operation_log.txt";
    private static final FileOperationLogDao INSTANCE = new FileOperationLogDao();
    private final List<OperationLogRecord> items = new ArrayList<OperationLogRecord>();
    private DataAccessException unavailable;
    private boolean needsLineBreak;

    private FileOperationLogDao() {
        try {
            Path file = Paths.get(FILE_NAME);
            if (Files.notExists(file)) {
                Files.createFile(file);
            }
            List<OperationLogRecord> loaded = new ArrayList<OperationLogRecord>();
            Set<String> ids = new HashSet<String>();
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    OperationLogRecord record = parseRecord(line);
                    if (!ids.add(record.getLogId())) {
                        throw new IllegalArgumentException("操作日志编号重复。");
                    }
                    loaded.add(record);
                }
            }
            // 最后一条有效记录可以没有行尾；下次追加时补上记录间的分隔换行。
            try (SeekableByteChannel channel = Files.newByteChannel(file, StandardOpenOption.READ)) {
                if (channel.size() > 0) {
                    ByteBuffer last = ByteBuffer.allocate(1);
                    channel.position(channel.size() - 1);
                    channel.read(last);
                    needsLineBreak = last.array()[0] != '\n' && last.array()[0] != '\r';
                }
            }
            items.addAll(loaded);
        } catch (IOException | RuntimeException e) {
            unavailable = new DataAccessException("操作日志加载失败，日志功能暂不可用，请管理员检查 operation_log.txt。", e);
        }
    }

    public static FileOperationLogDao getInstance() {
        return INSTANCE;
    }

    @Override
    public void append(OperationLogRecord record) {
        synchronized (items) {
            ensureAvailable();
            String line;
            try {
                validateRecord(record);
                for (OperationLogRecord item : items) {
                    if (item.getLogId().equals(record.getLogId())) {
                        throw new IllegalArgumentException("操作日志编号重复。");
                    }
                }
                line = formatRecord(record);
            } catch (IllegalArgumentException e) {
                throw new DataAccessException("操作日志记录格式错误，未写入日志。", e);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(FILE_NAME),
                    StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
                if (needsLineBreak) {
                    writer.newLine();
                }
                writer.write(line);
                writer.newLine();
            } catch (IOException | RuntimeException e) {
                unavailable = new DataAccessException("操作日志追加失败，日志功能暂不可用，请管理员检查 operation_log.txt。", e);
                throw unavailable;
            }
            // close 失败也不能发布到内存；普通追加不提供断电时的事务保证。
            items.add(record);
            needsLineBreak = false;
        }
    }

    @Override
    public List<OperationLogRecord> findAll() {
        synchronized (items) {
            ensureAvailable();
            return new ArrayList<OperationLogRecord>(items);
        }
    }

    private void ensureAvailable() {
        if (unavailable != null) {
            throw unavailable;
        }
    }

    private static void validateRecord(OperationLogRecord record) {
        if (record == null || isBlank(record.getLogId()) || isBlank(record.getUsername())
                || record.getOperateTime() == null || isBlank(record.getMethodFullName())
                || isBlank(record.getOperationDesc()) || record.getExceptionMsg() == null) {
            throw new IllegalArgumentException("操作日志记录格式错误。");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static OperationLogRecord parseRecord(String line) {
        List<String> fields = new ArrayList<String>();
        StringBuilder field = new StringBuilder();
        boolean escaped = false;
        boolean nullValue = false;
        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (escaped) {
                if (character == '0' && field.length() == 0) {
                    nullValue = true;
                } else if (character == 'r') {
                    field.append('\r');
                } else if (character == 'n') {
                    field.append('\n');
                } else if (character == '|' || character == '\\') {
                    field.append(character);
                } else {
                    throw new IllegalArgumentException("操作日志转义格式错误。");
                }
                escaped = false;
            } else if (character == '|') {
                fields.add(nullValue ? null : field.toString());
                field.setLength(0);
                nullValue = false;
            } else if (nullValue) {
                throw new IllegalArgumentException("操作日志空值标记格式错误。");
            } else if (character == '\\') {
                escaped = true;
            } else {
                field.append(character);
            }
        }
        if (escaped) {
            throw new IllegalArgumentException("操作日志转义格式错误。");
        }
        fields.add(nullValue ? null : field.toString());
        if (fields.size() != 8 || fields.get(2) == null) {
            throw new IllegalArgumentException("操作日志字段格式错误。");
        }
        OperationLogRecord record = new OperationLogRecord(fields.get(0), fields.get(1),
                LocalDateTime.parse(fields.get(2)), fields.get(3), fields.get(4),
                fields.get(5), fields.get(6), fields.get(7));
        validateRecord(record);
        return record;
    }

    private static String formatRecord(OperationLogRecord record) {
        String[] fields = {record.getLogId(), record.getUsername(), record.getOperateTime().toString(),
                record.getMethodFullName(), record.getOperationDesc(), record.getParams(),
                record.getResultInfo(), record.getExceptionMsg()};
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                line.append('|');
            }
            line.append(escape(fields[i]));
        }
        return line.toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "\\0";
        }
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\\' || character == '|') {
                escaped.append('\\').append(character);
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
}
