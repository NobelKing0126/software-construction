package dao.base;

import dao.BaseDao;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Single in-memory cache shared by file and JDBC DAO implementations.
 */
public class CachedDao<T> implements BaseDao<T> {
    private final List<T> items;
    private final Consumer<List<T>> saver;

    protected CachedDao(List<T> items, Consumer<List<T>> saver) {
        this.items = items;
        this.saver = saver;
    }

    @Override
    public void add(T item) {
        synchronized (items) {
            items.add(item);
        }
    }

    @Override
    public void remove(T item) {
        synchronized (items) {
            items.remove(item);
        }
    }

    @Override
    public List<T> findAll() {
        synchronized (items) {
            return new ArrayList<>(items);
        }
    }

    @Override
    public void save() {
        synchronized (items) {
            saver.accept(new ArrayList<>(items));
        }
    }

    public void removeAndSave(T item) {
        synchronized (items) {
            List<T> remaining = new ArrayList<>(items);
            remaining.remove(item);
            saver.accept(remaining);
            items.remove(item);
        }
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
