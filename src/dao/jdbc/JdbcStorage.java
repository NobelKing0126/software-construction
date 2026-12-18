package dao.jdbc;

import common.exception.DataAccessException;
import utils.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO 使用的查询、事务性整表替换和行映射辅助方法。
 * <p>
 * 查询会自动关闭连接、语句和结果集；保存在一个事务中先删除旧记录、批量插入新记录并提交，
 * 任一步失败都会回滚并转换为 {@link DataAccessException}。
 */
final class JdbcStorage {
    /**
     * 工具类禁止外部实例化。
     */
    private JdbcStorage() {
    }

    /**
     * 执行查询并逐行映射为实体列表。
     *
     * @param settings JDBC 连接配置
     * @param selectSql 查询 SQL
     * @param reader 结果集行读取器
     * @param operation 失败提示中使用的操作名称
     * @param <T> 实体类型
     * @return 按查询结果顺序生成的实体列表
     * @throws DataAccessException 连接、查询或行映射失败时抛出
     */
    static <T> List<T> load(JdbcUtil.Settings settings, String selectSql,
                            RowReader<T> reader, String operation) {
        List<T> loaded = new ArrayList<T>();
        try (Connection connection = JdbcUtil.open(settings);
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(selectSql)) {
            while (result.next()) {
                loaded.add(reader.read(result));
            }
        } catch (DataAccessException e) {
            throw e;
        } catch (SQLException | RuntimeException e) {
            throw JdbcUtil.failure(operation, e);
        }
        return loaded;
    }

    /**
     * 在单个事务中用给定实体列表替换整张表。
     * <p>
     * 先删除表中现有记录，再按列表顺序批量绑定并插入新记录，全部成功后提交；失败则回滚。
     *
     * @param settings JDBC 连接配置
     * @param table 待替换的数据表名
     * @param insertSql 插入记录的 SQL
     * @param items 替换后的完整实体列表
     * @param writer 将实体绑定到插入语句的写入器
     * @param <T> 实体类型
     * @throws DataAccessException 连接、删除、插入、提交或回滚失败时抛出
     */
    static <T> void save(JdbcUtil.Settings settings, String table, String insertSql,
                         List<T> items, RowWriter<T> writer) {
        try (Connection connection = JdbcUtil.open(settings)) {
            connection.setAutoCommit(false);
            try {
                try (Statement delete = connection.createStatement();
                     PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    delete.executeUpdate("DELETE FROM " + table);
                    for (int i = 0; i < items.size(); i++) {
                        writer.bind(insert, items.get(i), i);
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    throw JdbcUtil.failure("保存及回滚", rollbackFailure);
                }
                throw JdbcUtil.failure("保存", e);
            }
        } catch (DataAccessException e) {
            throw e;
        } catch (SQLException e) {
            throw JdbcUtil.failure("保存", e);
        }
    }

    /**
     * 将结果集当前行映射为实体。
     *
     * @param <T> 实体类型
     */
    interface RowReader<T> {
        /**
         * 读取结果集当前行。
         *
         * @param result 已定位到当前行的结果集
         * @return 映射得到的实体
         * @throws SQLException 读取列值失败时抛出
         */
        T read(ResultSet result) throws SQLException;
    }

    /**
     * 将实体字段绑定到预编译插入语句。
     *
     * @param <T> 实体类型
     */
    interface RowWriter<T> {
        /**
         * 为一条待插入实体设置参数。
         *
         * @param statement 插入预编译语句
         * @param item 待插入实体
         * @param order 实体在列表中的顺序索引，从 {@code 0} 开始
         * @throws SQLException 绑定参数失败时抛出
         */
        void bind(PreparedStatement statement, T item, int order) throws SQLException;
    }
}
