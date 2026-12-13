package dao.jdbc;
import common.exception.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import utils.JdbcUtil;
/** JDBC query and transactional replacement helpers. */
final class JdbcStorage {
    interface RowReader<T> {
        T read(ResultSet result) throws SQLException;
    }
    interface RowWriter<T> {
        void bind(PreparedStatement statement, T item, int order) throws SQLException;
    }
    private JdbcStorage() { }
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
}
