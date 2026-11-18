package dao;

import entity.CampusResource;
import java.util.List;

public interface ResourceDao extends BaseDao<CampusResource> {
    List<CampusResource> findAll();

    CampusResource findById(String id);

    void remove(CampusResource resource);
}
