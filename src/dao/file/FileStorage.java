package dao.file;

import common.exception.DataAccessException;
import utils.FileUtil;
import utils.TextUtil;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * File loading, replacement and append helpers with safe failure translation.
 */
final class FileStorage {
    private FileStorage() {
    }

    static <T> List<T> load(String fileName, Function<List<String[]>, List<T>> parser) {
        try {
            List<String[]> records = new ArrayList<>();
            for (String line : FileUtil.readLines(fileName)) {
                records.add(TextUtil.splitRecord(line, false));
            }
            return parser.apply(records);
        } catch (IOException | RuntimeException e) {
            throw failure(fileName, "读取", e);
        }
    }

    static <T> void save(String fileName, List<T> items, Function<T, String[]> formatter) {
        try {
            List<String> lines = new ArrayList<>();
            for (T item : items) lines.add(TextUtil.joinRecord(false, formatter.apply(item)));
            FileUtil.writeLines(fileName, lines);
        } catch (IOException | RuntimeException e) {
            throw failure(fileName, "保存", e);
        }
    }

    static List<String> readLines(String fileName, String failureMessage) {
        try {
            return FileUtil.readLines(fileName);
        } catch (IOException | RuntimeException e) {
            throw new DataAccessException(failureMessage, e);
        }
    }

    static void appendLine(String fileName, String line, String failureMessage) {
        try {
            FileUtil.appendLine(fileName, line);
        } catch (IOException | RuntimeException e) {
            throw new DataAccessException(failureMessage, e);
        }
    }

    private static DataAccessException failure(String fileName, String operation, Exception cause) {
        return new DataAccessException(operation + "数据失败："
                + Paths.get(fileName).toAbsolutePath() + "。" + cause.getMessage(), cause);
    }
}
