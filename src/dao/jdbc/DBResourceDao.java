package dao.jdbc;

import dao.ResourceDao;
import dao.base.CachedDao;
import entity.CampusResource;
import enums.ResourceStatus;
import utils.JdbcUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 基于 {@code campus_resources} 表的校园资源 JDBC DAO。
 * <p>
 * 首次获取单例时按 {@code sort_order} 加载全部资源到内存，之后的增删改由
 * {@link JdbcStorage#save} 在一个事务中整表写回；查询返回共享实体。
 */
public final class DBResourceDao extends CachedDao<CampusResource> implements ResourceDao {
    private static DBResourceDao instance;

    /**
     * 从数据库加载校园资源并配置事务性整表保存回调。
     *
     * @param settings JDBC 连接配置
     * @throws common.exception.DataAccessException 资源数据读取或映射失败时抛出
     */
    private DBResourceDao(JdbcUtil.Settings settings) {
        super(JdbcStorage.load(settings,
                        "SELECT resource_id, name, resource_type, status, location, description FROM campus_resources ORDER BY sort_order",
                        DBResourceDao::read, "读取"),
                items -> JdbcStorage.save(settings, "campus_resources",
                        "INSERT INTO campus_resources (sort_order, resource_id, name, resource_type, status, location, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        items, DBResourceDao::bind));
    }

    /**
     * 使用首次调用提供的配置创建并返回校园资源 DAO 单例。
     *
     * @param settings JDBC 连接配置
     * @return 全局共享的校园资源 DAO 实例
     */
    public static synchronized DBResourceDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBResourceDao(settings);
        return instance;
    }

    /**
     * 将结果集当前行映射为校园资源实体。
     *
     * @param result 已定位到当前行的结果集
     * @return 校园资源实体
     * @throws SQLException 读取列值失败时抛出
     */
    private static CampusResource read(ResultSet result) throws SQLException {
        return new CampusResource(result.getString("resource_id"), result.getString("name"),
                result.getString("resource_type"), ResourceStatus.valueOf(result.getString("status")),
                result.getString("location"), result.getString("description"));
    }

    /**
     * 将校园资源字段绑定到插入语句。
     *
     * @param statement 资源表插入语句
     * @param resource 待插入资源
     * @param order 资源列表中的顺序索引
     * @throws SQLException 绑定参数失败时抛出
     */
    private static void bind(PreparedStatement statement, CampusResource resource, int order)
            throws SQLException {
        int i = 1;
        statement.setInt(i++, order);
        statement.setString(i++, resource.getId());
        statement.setString(i++, resource.getName());
        statement.setString(i++, resource.getType());
        statement.setString(i++, resource.getStatus().name());
        statement.setString(i++, resource.getLocation());
        statement.setString(i, resource.getDescription());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }
}
