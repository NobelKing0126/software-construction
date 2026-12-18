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
 * 文本文件 DAO 使用的加载、整表替换和追加辅助方法。
 * <p>
 * 将文件读写及解析过程中的 {@link IOException} 和运行时异常统一转换为
 * {@link DataAccessException}，避免底层存储异常直接泄漏给服务层。
 */
final class FileStorage {
    /**
     * 工具类禁止外部实例化。
     */
    private FileStorage() {
    }

    /**
     * 读取文本文件并解析为实体列表。
     *
     * @param fileName 相对或绝对文件路径
     * @param parser 将按行拆分后的字段数组转换为实体列表的解析器
     * @param <T> 实体类型
     * @return 解析得到的实体列表
     * @throws DataAccessException 读取、字段拆分或解析失败时抛出
     */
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

    /**
     * 将实体列表格式化为文本行并整体写回文件。
     *
     * @param fileName 相对或绝对文件路径
     * @param items 待保存的实体列表
     * @param formatter 将单个实体转换为字段数组的格式化器
     * @param <T> 实体类型
     * @throws DataAccessException 格式化或写入失败时抛出
     */
    static <T> void save(String fileName, List<T> items, Function<T, String[]> formatter) {
        try {
            List<String> lines = new ArrayList<>();
            for (T item : items) lines.add(TextUtil.joinRecord(false, formatter.apply(item)));
            FileUtil.writeLines(fileName, lines);
        } catch (IOException | RuntimeException e) {
            throw failure(fileName, "保存", e);
        }
    }

    /**
     * 读取文件中的全部原始文本行。
     *
     * @param fileName 相对或绝对文件路径
     * @param failureMessage 读取失败时使用的异常提示
     * @return 文件中的文本行列表
     * @throws DataAccessException 读取失败时抛出，并保留原始异常作为 cause
     */
    static List<String> readLines(String fileName, String failureMessage) {
        try {
            return FileUtil.readLines(fileName);
        } catch (IOException | RuntimeException e) {
            throw new DataAccessException(failureMessage, e);
        }
    }

    /**
     * 向文件末尾追加一行文本。
     *
     * @param fileName 相对或绝对文件路径
     * @param line 待追加的文本行
     * @param failureMessage 追加失败时使用的异常提示
     * @throws DataAccessException 追加失败时抛出，并保留原始异常作为 cause
     */
    static void appendLine(String fileName, String line, String failureMessage) {
        try {
            FileUtil.appendLine(fileName, line);
        } catch (IOException | RuntimeException e) {
            throw new DataAccessException(failureMessage, e);
        }
    }

    /**
     * 构造包含文件绝对路径和原始错误信息的统一数据访问异常。
     *
     * @param fileName 操作失败的文件路径
     * @param operation 操作名称，如“读取”或“保存”
     * @param cause 原始异常
     * @return 统一的数据访问异常
     */
    private static DataAccessException failure(String fileName, String operation, Exception cause) {
        return new DataAccessException(operation + "数据失败："
                + Paths.get(fileName).toAbsolutePath() + "。" + cause.getMessage(), cause);
    }
}
