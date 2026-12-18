package dao.file;

import dao.ResourceDao;
import dao.base.CachedDao;
import entity.CampusResource;
import enums.ResourceStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * 基于 {@code resource.txt} 的校园资源 DAO。
 * <p>
 * 首次获取单例时由 {@link FileStorage} 加载全部资源到内存，查询返回共享实体；
 * 修改实体或增删后，调用方需显式调用 {@link #save()} 写回整个文件。
 */
public class FileResourceDao extends CachedDao<CampusResource> implements ResourceDao {
    private static final String FILE_NAME = "resource.txt";
    private static final int FIELD_COUNT = 6;
    private static final int ID = 0, NAME = 1, TYPE = 2, STATUS = 3, LOCATION = 4, DESCRIPTION = 5;
    private static FileResourceDao instance;

    /**
     * 加载资源文件并配置整表保存回调。
     *
     * @throws common.exception.DataAccessException 资源文件读取或解析失败时抛出
     */
    private FileResourceDao() {
        super(FileStorage.load(FILE_NAME, FileResourceDao::parseRecords),
                items -> FileStorage.save(FILE_NAME, items, FileResourceDao::formatRecord));
    }

    /**
     * 获取校园资源 DAO 的线程安全懒加载单例。
     *
     * @return 全局共享的校园资源 DAO 实例
     */
    public static synchronized FileResourceDao getInstance() {
        if (instance == null) instance = new FileResourceDao();
        return instance;
    }

    /**
     * 将字段数组列表解析为校园资源集合。
     *
     * @param records 从资源文件读取的字段数组列表
     * @return 解析后的校园资源列表
     * @throws IllegalArgumentException 记录字段数量或资源状态无效时抛出
     */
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

    /**
     * 将校园资源实体格式化为资源文件的字段数组。
     *
     * @param resource 待格式化的校园资源
     * @return 依次包含 ID、名称、类型、状态、位置和说明的字段数组
     */
    private static String[] formatRecord(CampusResource resource) {
        return new String[]{resource.getId(), resource.getName(), resource.getType(),
                resource.getStatus().name(), resource.getLocation(), resource.getDescription()};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CampusResource findById(String id) {
        return findFirst(resource -> resource.getId().equals(id));
    }
}
