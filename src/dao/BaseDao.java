package dao;

import java.io.IOException;

// Common DAO operations. Compiled and verified with Temurin JDK 8 (1.8.0_504).
public interface BaseDao<T> {
    void add(T item);

    void save() throws IOException;
}
