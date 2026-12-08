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
import java.util.function.Predicate;

// The same in-memory contract as AbstractFileDao; each save replaces one table in a transaction.
abstract class AbstractJdbcDao<T> implements BaseDao<T> {
    interface RowReader<T> {
        T read(ResultSet result) throws SQLException;
    }

    interface RowWriter<T> {
        void bind(PreparedStatement statement, T item, int order) throws SQLException;
    }

    protected final List<T> items = new ArrayList<T>();
    private final String table;
    private final String insertSql;
    private final RowWriter<T> writer;

    protected AbstractJdbcDao(String table, String selectSql, String insertSql,
            RowReader<T> reader, RowWriter<T> writer) {
        this.table = table;
        this.insertSql = insertSql;
        this.writer = writer;
        try (Connection connection = JdbcUtil.open();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(selectSql)) {
            while (result.next()) {
                items.add(reader.read(result));
            }
        } catch (DataAccessException e) {
            throw e;
        } catch (SQLException | RuntimeException e) {
            throw JdbcUtil.failure("读取", e);
        }
    }

    @Override
    public void add(T item) {
        synchronized (items) {
            items.add(item);
        }
    }

    @Override
    public void save() {
        synchronized (items) {
            saveItems(items);
        }
    }

    protected final void saveItems(List<T> savedItems) {
        try (Connection connection = JdbcUtil.open()) {
            connection.setAutoCommit(false);
            try {
                try (Statement delete = connection.createStatement();
                        PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    delete.executeUpdate("DELETE FROM " + table);
                    for (int i = 0; i < savedItems.size(); i++) {
                        writer.bind(insert, savedItems.get(i), i);
                        insert.executeUpdate();
                    }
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

    public void remove(T item) {
        synchronized (items) {
            items.remove(item);
        }
    }

    public List<T> findAll() {
        synchronized (items) {
            return new ArrayList<T>(items);
        }
    }

    protected final T findFirst(Predicate<T> predicate) {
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
