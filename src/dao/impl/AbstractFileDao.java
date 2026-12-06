package dao.impl;

import dao.BaseDao;
import common.DataAccessException;
import utils.FileUtil;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

// Shared file DAO storage and lookup. Verified with Temurin JDK 8 (1.8.0_504).
public abstract class AbstractFileDao<T> implements BaseDao<T> {
    protected final List<T> items;
    private final String fileName;
    private final Function<T, String[]> formatter;

    protected AbstractFileDao(String fileName,
            Function<List<String[]>, List<T>> parser, Function<T, String[]> formatter) {
        this.fileName = fileName;
        this.formatter = formatter;
        try {
            this.items = parser.apply(FileUtil.readRecords(fileName));
        } catch (IOException | RuntimeException e) {
            throw dataAccessFailure("读取", e);
        }
    }

    @Override
    public void add(T item) {
        synchronized (items) {
            items.add(item);
        }
    }

    @Override
    public void save() {
        synchronized (items) {
            saveItems(items);
        }
    }

    protected void saveItems(List<T> savedItems) {
        try {
            List<String[]> records = new ArrayList<String[]>();
            for (T item : savedItems) {
                records.add(formatter.apply(item));
            }
            FileUtil.writeRecords(fileName, records);
        } catch (IOException | RuntimeException e) {
            throw dataAccessFailure("保存", e);
        }
    }

    private DataAccessException dataAccessFailure(String operation, Exception cause) {
        return new DataAccessException(operation + "数据失败："
                + Paths.get(fileName).toAbsolutePath() + "。" + cause.getMessage(), cause);
    }

    protected T findFirst(Predicate<T> predicate) {
        synchronized (items) {
            for (T item : items) {
                if (predicate.test(item)) {
                    return item;
                }
            }
            return null;
        }
    }
}
