package utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
public final class TextUtil {
    private static final char SEPARATOR = '|';
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private TextUtil() {
    }
    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
    public static LocalDateTime parseDateTime(String value) {
        return LocalDateTime.parse(value, DATE_TIME);
    }
    public static String uniqueUuid(Predicate<String> exists) {
        String id;
        do {
            id = UUID.randomUUID().toString();
        } while (exists.test(id));
        return id;
    }
    public static String joinRecord(boolean nullMarker, String... fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) line.append(SEPARATOR);
            line.append(escape(fields[i], nullMarker));
        }
        return line.toString();
    }
    public static String[] splitRecord(String line, boolean nullMarker) {
        List<String> fields = new ArrayList<String>();
        StringBuilder field = new StringBuilder();
        boolean escaped = false;
        boolean nullValue = false;
        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (escaped) {
                if (nullMarker && character == '0' && field.length() == 0) {
                    nullValue = true;
                } else if (character == 'r') field.append('\r');
                else if (character == 'n') field.append('\n');
                else if (character == SEPARATOR || character == '\\') field.append(character);
                else {
                    throw new IllegalArgumentException("字段转义格式错误。");
                }
                escaped = false;
            } else if (character == SEPARATOR) {
                fields.add(nullValue ? null : field.toString());
                field.setLength(0);
                nullValue = false;
            } else if (nullValue) {
                throw new IllegalArgumentException("空值标记格式错误。");
            } else if (character == '\\') escaped = true;
            else field.append(character);
        }
        if (escaped) throw new IllegalArgumentException("字段转义格式错误。");
        fields.add(nullValue ? null : field.toString());
        return fields.toArray(new String[fields.size()]);
    }
    private static String escape(String value, boolean nullMarker) {
        if (value == null) {
            if (nullMarker) return "\\0";
            throw new IllegalArgumentException("字段不能为空。");
        }
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\\' || character == SEPARATOR) escaped.append('\\').append(character);
            else if (character == '\r') escaped.append("\\r");
            else if (character == '\n') escaped.append("\\n");
            else escaped.append(character);
        }
        return escaped.toString();
    }
}
