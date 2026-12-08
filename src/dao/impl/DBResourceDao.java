package dao.impl;

import dao.ResourceDao;
import entity.CampusResource;
import enums.ResourceStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// MySQL implementation of the existing in-memory ResourceDao contract. Temurin JDK 8.
public final class DBResourceDao extends AbstractJdbcDao<CampusResource> implements ResourceDao {
    private static DBResourceDao instance;

    private DBResourceDao() {
        super("campus_resources",
                "SELECT resource_id, name, resource_type, status, location, description FROM campus_resources ORDER BY sort_order",
                "INSERT INTO campus_resources (sort_order, resource_id, name, resource_type, status, location, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                DBResourceDao::read, DBResourceDao::bind);
    }

    public static synchronized DBResourceDao getInstance() {
        if (instance == null) {
            instance = new DBResourceDao();
        }
        return instance;
    }

    private static CampusResource read(ResultSet result) throws SQLException {
        return new CampusResource(result.getString("resource_id"), result.getString("name"),
                result.getString("resource_type"), ResourceStatus.valueOf(result.getString("status")),
                result.getString("location"), result.getString("description"));
    }

    private static void bind(PreparedStatement statement, CampusResource resource, int order)
            throws SQLException {
        statement.setInt(1, order);
        statement.setString(2, resource.getId());
        statement.setString(3, resource.getName());
        statement.setString(4, resource.getType());
        statement.setString(5, resource.getStatus().name());
        statement.setString(6, resource.getLocation());
        statement.setString(7, resource.getDescription());
    }

    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }

    @Override
    public void removeAndSave(CampusResource resource) {
        synchronized (items) {
            List<CampusResource> remaining = new ArrayList<CampusResource>(items);
            remaining.remove(resource);
            saveItems(remaining);
            items.remove(resource);
        }
    }
}
