package dao.impl;
import common.DataAccessException;
import dao.BaseDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
// The same in-memory contract as AbstractFileDao; each save replaces one table in a transaction.
abstract class AbstractJdbcDao<T> extends AbstractCachedDao<T> {
    interface RowReader<T> {
        T read(ResultSet result) throws SQLException;
    }
    interface RowWriter<T> {
        void bind(PreparedStatement statement, T item, int order) throws SQLException;
    }
    private final String table;
    private final String insertSql;
    private final RowWriter<T> writer;
    private final JdbcUtil.Settings settings;
    protected AbstractJdbcDao(JdbcUtil.Settings settings, String table, String selectSql, String insertSql,
            RowReader<T> reader, RowWriter<T> writer) {
        super(load(settings, selectSql, reader));
        this.settings = settings;
        this.table = table;
        this.insertSql = insertSql;
        this.writer = writer;
    }
    private static <T> List<T> load(JdbcUtil.Settings settings, String selectSql, RowReader<T> reader) {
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
            throw JdbcUtil.failure("读取", e);
        }
        return loaded;
    }
    @Override
    protected final void persist(List<T> savedItems) {
        try (Connection connection = JdbcUtil.open(settings)) {
            connection.setAutoCommit(false);
            try {
                try (Statement delete = connection.createStatement();
                        PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    delete.executeUpdate("DELETE FROM " + table);
                    for (int i = 0; i < savedItems.size(); i++) {
                        writer.bind(insert, savedItems.get(i), i);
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
