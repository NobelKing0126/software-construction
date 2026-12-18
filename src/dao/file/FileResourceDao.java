package dao.file;

import dao.ResourceDao;
import dao.base.CachedDao;
import entity.CampusResource;
import enums.ResourceStatus;

import java.util.ArrayList;
import java.util.List;

public class FileResourceDao extends CachedDao<CampusResource> implements ResourceDao {
    private static final String FILE_NAME = "resource.txt";
    private static final int FIELD_COUNT = 6;
    private static final int ID = 0, NAME = 1, TYPE = 2, STATUS = 3, LOCATION = 4, DESCRIPTION = 5;
    private static FileResourceDao instance;

    private FileResourceDao() {
        super(FileStorage.load(FILE_NAME, FileResourceDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileResourceDao::formatRecord));
    }

    public static synchronized FileResourceDao getInstance() {
        if (instance == null) instance = new FileResourceDao();
        return instance;
    }

    private static List<CampusResource> parseRecords(List<String[]> records) {
        List<CampusResource> resources = new ArrayList<>();
        for (String[] fields : records) {
            if (fields.length != FIELD_COUNT) {
                throw new IllegalArgumentException("资源数据文件格式错误。");
            }
            resources.add(new CampusResource(fields[ID], fields[NAME], fields[TYPE],
                    ResourceStatus.valueOf(fields[STATUS]), fields[LOCATION], fields[DESCRIPTION]));
        }
        return resources;
    }

    private static String[] formatRecord(CampusResource resource) {
        return new String[]{resource.getId(), resource.getName(), resource.getType(),
                resource.getStatus().name(), resource.getLocation(), resource.getDescription()};
    }

    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }
}
