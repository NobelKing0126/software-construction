package dao;

// Common DAO operations. Compiled and verified with Temurin JDK 8 (1.8.0_504).
public interface BaseDao<T> {
    // 仅加入内存，持久化需要显式调用 save。
    void add(T item);

    // 失败抛出 DataAccessException 并保留原文件，不回滚调用前对实体的修改。
    void save();
}
