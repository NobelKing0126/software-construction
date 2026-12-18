package dao.base;

import dao.BaseDao;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 文件与 JDBC DAO 共用的线程安全内存缓存基类。
 * <p>
 * 所有集合读写都以 {@code items} 为锁。{@link #findAll()} 返回新的列表副本，
 * 但列表元素仍与缓存共享；{@code add}、{@code remove} 和 {@code removeAndSave}
 * 只修改内存或按实现提交持久化，普通增删后需显式调用 {@link #save()}。
 *
 * @param <T> 缓存的实体类型
 */
public class CachedDao<T> implements BaseDao<T> {
    private final List<T> items;
    private final Consumer<List<T>> saver;

    /**
     * 使用初始实体集合和持久化回调创建缓存。
     *
     * @param items 初始实体列表，由当前 DAO 作为内部缓存持有
     * @param saver 接收完整列表快照的持久化回调
     */
    protected CachedDao(List<T> items, Consumer<List<T>> saver) {
        this.items = items;
        this.saver = saver;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void add(T item) {
        synchronized (items) {
            items.add(item);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void remove(T item) {
        synchronized (items) {
            items.remove(item);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<T> findAll() {
        synchronized (items) {
            return new ArrayList<>(items);
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * 在持有缓存锁期间将当前列表的快照交给持久化回调，避免回调遍历时缓存被并发修改。
     */
    @Override
    public void save() {
        synchronized (items) {
            saver.accept(new ArrayList<>(items));
        }
    }

    /**
     * 持久化删除指定实体。
     * <p>
     * 先对不含目标实体的副本执行持久化，保存成功后才从内存集合移除该实体；
     * 保存失败时内存集合及其顺序保持不变。
     *
     * @param item 待删除的实体
     * @throws common.exception.DataAccessException 持久化回调失败时抛出
     */
    public void removeAndSave(T item) {
        synchronized (items) {
            List<T> remaining = new ArrayList<>(items);
            remaining.remove(item);
            saver.accept(remaining);
            items.remove(item);
        }
    }

    /**
     * 在缓存中查找第一个满足条件的实体。
     *
     * @param predicate 实体匹配条件
     * @return 第一个匹配的共享实体；没有匹配项时返回 {@code null}
     */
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
