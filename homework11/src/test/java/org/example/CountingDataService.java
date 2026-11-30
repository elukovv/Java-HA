package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.core.InMemoryDataService;

import java.util.Optional;

final class CountingDataService implements DataService {
    final DataService storage = new InMemoryDataService();
    int finds;
    int saves;
    int deletes;
    RuntimeException failure;

    @Override
    public Optional<String> findDataByKey(String key) {
        finds++;
        checkFailure();
        return storage.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        saves++;
        checkFailure();
        storage.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        deletes++;
        checkFailure();
        return storage.deleteData(key);
    }

    private void checkFailure() {
        if (failure != null) {
            throw failure;
        }
    }
}
