package dao.impl;

import dao.ResourceDao;
import entity.CampusResource;
import utils.FileUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FileResourceDao extends AbstractFileDao<CampusResource> implements ResourceDao {
    private static final FileResourceDao INSTANCE;

    static {
        try {
            INSTANCE = new FileResourceDao();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FileResourceDao() throws IOException {
        super(FileUtil.loadResources());
    }

    public static FileResourceDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<CampusResource> findAll() {
        return new ArrayList<CampusResource>(items);
    }

    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }

    @Override
    public void remove(CampusResource resource) {
        items.remove(resource);
    }

    @Override
    public void save() throws IOException {
        FileUtil.saveResources(items);
    }
}
