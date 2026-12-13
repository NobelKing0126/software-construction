package dao.impl;
import dao.BaseDao;
import common.DataAccessException;
import utils.FileUtil;
import utils.TextUtil;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
// Shared file DAO storage and lookup. Verified with Temurin JDK 8 (1.8.0_504).
public abstract class AbstractFileDao<T> extends AbstractCachedDao<T> {
    private final String fileName;
    private final Function<T, String[]> formatter;
    protected AbstractFileDao(String fileName,
            Function<List<String[]>, List<T>> parser, Function<T, String[]> formatter) {
        super(load(fileName, parser));
        this.fileName = fileName;
        this.formatter = formatter;
    }
    private static <T> List<T> load(String fileName, Function<List<String[]>, List<T>> parser) {
        try {
            List<String[]> records = new ArrayList<String[]>();
            for (String line : FileUtil.readLines(fileName)) {
                records.add(TextUtil.splitRecord(line, false));
            }
            return parser.apply(records);
        } catch (IOException | RuntimeException e) {
            throw dataAccessFailure(fileName, "读取", e);
        }
    }
    @Override
    protected void persist(List<T> savedItems) {
        try {
            List<String> lines = new ArrayList<String>();
            for (T item : savedItems) {
                lines.add(TextUtil.joinRecord(false, formatter.apply(item)));
            }
            FileUtil.writeLines(fileName, lines);
        } catch (IOException | RuntimeException e) {
            throw dataAccessFailure(fileName, "保存", e);
        }
    }
    private static DataAccessException dataAccessFailure(String fileName, String operation, Exception cause) {
        return new DataAccessException(operation + "数据失败："
                + Paths.get(fileName).toAbsolutePath() + "。" + cause.getMessage(), cause);
    }
}
