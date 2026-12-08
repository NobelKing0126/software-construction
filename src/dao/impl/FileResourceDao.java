package dao.impl;

import dao.ResourceDao;
import entity.CampusResource;
import enums.ResourceStatus;

import java.util.ArrayList;
import java.util.List;

public class FileResourceDao extends AbstractFileDao<CampusResource> implements ResourceDao {
    private static final String FILE_NAME = "resource.txt";
    private static FileResourceDao instance;

    private FileResourceDao() {
        super(FILE_NAME, FileResourceDao::parseRecords, FileResourceDao::formatRecord);
    }

    public static synchronized FileResourceDao getInstance() {
        if (instance == null) {
            instance = new FileResourceDao();
        }
        return instance;
    }

    private static List<CampusResource> parseRecords(List<String[]> records) {
        List<CampusResource> resources = new ArrayList<CampusResource>();
        for (String[] fields : records) {
            if (fields.length != 6) {
                throw new IllegalArgumentException("资源数据文件格式错误。");
            }
            resources.add(new CampusResource(fields[0], fields[1], fields[2],
                    ResourceStatus.valueOf(fields[3]), fields[4], fields[5]));
        }
        return resources;
    }

    private static String[] formatRecord(CampusResource resource) {
        return new String[]{resource.getId(), resource.getName(), resource.getType(),
                resource.getStatus().name(), resource.getLocation(), resource.getDescription()};
    }

    @Override
    public List<CampusResource> findAll() {
        synchronized (items) {
            return new ArrayList<CampusResource>(items);
        }
    }

    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }

    @Override
    public void remove(CampusResource resource) {
        synchronized (items) {
            items.remove(resource);
        }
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
