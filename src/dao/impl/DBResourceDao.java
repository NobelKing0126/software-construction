package dao.impl;
import dao.ResourceDao;
import entity.CampusResource;
import enums.ResourceStatus;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
// MySQL implementation of the existing in-memory ResourceDao contract. Temurin JDK 8.
public final class DBResourceDao extends AbstractJdbcDao<CampusResource> implements ResourceDao {
    private static DBResourceDao instance;
    private DBResourceDao(JdbcUtil.Settings settings) {
        super(settings, "campus_resources",
                "SELECT resource_id, name, resource_type, status, location, description FROM campus_resources ORDER BY sort_order",
                "INSERT INTO campus_resources (sort_order, resource_id, name, resource_type, status, location, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                DBResourceDao::read, DBResourceDao::bind);
    }
    public static synchronized DBResourceDao getInstance(JdbcUtil.Settings settings) {
        if (instance == null) instance = new DBResourceDao(settings);
        return instance;
    }
    private static CampusResource read(ResultSet result) throws SQLException {
        return new CampusResource(result.getString("resource_id"), result.getString("name"),
                result.getString("resource_type"), ResourceStatus.valueOf(result.getString("status")),
                result.getString("location"), result.getString("description"));
    }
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
    @Override
    public CampusResource findById(String id) { return findFirst(resource -> resource.getId().equals(id)); }
}
