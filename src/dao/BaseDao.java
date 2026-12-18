package dao;

import java.util.List;

/**
 * 通用数据访问接口，定义实体的内存增删、查询和持久化操作。
 * <p>
 * 查询返回的列表是新副本，但列表元素仍引用 DAO 内部保存的实体；
 * 修改实体字段会影响 DAO 内存中的数据。当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
 *
 * @param <T> DAO 管理的实体类型
 */
public interface BaseDao<T> {
    /**
     * 将实体加入 DAO 的内存集合，不自动持久化。
     *
     * @param item 待加入的实体
     */
    void add(T item);

    /**
     * 将当前内存集合持久化到存储。
     * <p>
     * 保存失败时抛出 {@link common.exception.DataAccessException}；实现应保留原持久化数据，
     * 调用前对实体所做的修改不会自动回滚。
     *
     * @throws common.exception.DataAccessException 持久化失败时抛出
     */
    void save();

    /**
     * 从 DAO 的内存集合移除指定实体，不自动持久化。
     *
     * @param item 待移除的实体
     */
    void remove(T item);

    /**
     * 返回当前内存集合的独立列表副本。
     * <p>
     * 修改返回列表不会改变 DAO 内部列表结构，但其中的实体对象仍与 DAO 共享。
     *
     * @return 包含当前全部实体的新列表
     */
    List<T> findAll();
}
