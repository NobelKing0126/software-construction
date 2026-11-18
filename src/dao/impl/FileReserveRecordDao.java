package dao.impl;

import dao.ReserveRecordDao;
import entity.ReserveRecord;
import utils.FileUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FileReserveRecordDao extends AbstractFileDao<ReserveRecord> implements ReserveRecordDao {
    private static final FileReserveRecordDao INSTANCE;

    static {
        try {
            INSTANCE = new FileReserveRecordDao();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FileReserveRecordDao() throws IOException {
        super(FileUtil.loadReserves());
    }

    public static FileReserveRecordDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<ReserveRecord> findAll() {
        return new ArrayList<ReserveRecord>(items);
    }

    @Override
    public ReserveRecord findById(String id) {
        return findFirst(record -> record.getRecordId().equals(id));
    }

    @Override
    public void remove(ReserveRecord record) {
        items.remove(record);
    }

    @Override
    public void save() throws IOException {
        FileUtil.saveReserves(items);
    }
}
