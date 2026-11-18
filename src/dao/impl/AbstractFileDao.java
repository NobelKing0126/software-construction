package dao.impl;

import dao.BaseDao;
import java.util.List;
import java.util.function.Predicate;

// Shared file DAO storage and lookup. Verified with Temurin JDK 8 (1.8.0_504).
public abstract class AbstractFileDao<T> implements BaseDao<T> {
    protected final List<T> items;

    protected AbstractFileDao(List<T> items) {
        this.items = items;
    }

    @Override
    public void add(T item) {
        items.add(item);
    }

    protected T findFirst(Predicate<T> predicate) {
        for (T item : items) {
            if (predicate.test(item)) {
                return item;
            }
        }
        return null;
    }
}
