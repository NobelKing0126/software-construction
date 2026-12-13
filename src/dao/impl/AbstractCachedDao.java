package dao.impl;

import dao.BaseDao;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
/** Shared in-memory CRUD and persistence contract for file and JDBC DAOs. */
abstract class AbstractCachedDao<T> implements BaseDao<T> {
    protected final List<T> items;
    protected AbstractCachedDao(List<T> items) {
        this.items = items;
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
            return new ArrayList<T>(items);
        }
    }
    @Override
    public void save() {
        synchronized (items) {
            persist(items);
        }
    }
    public void removeAndSave(T item) {
        synchronized (items) {
            List<T> remaining = new ArrayList<T>(items);
            remaining.remove(item);
            persist(remaining);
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
    protected boolean exists(Predicate<T> predicate) {
        return findFirst(predicate) != null;
    }
    protected abstract void persist(List<T> savedItems);
}
