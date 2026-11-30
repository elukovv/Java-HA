package org.example.dataservice.decorator;

import org.example.dataservice.api.DataService;

import java.util.Objects;
import java.util.Optional;

public abstract class DataServiceDecorator implements DataService {
    protected final DataService delegate;

    protected DataServiceDecorator(DataService delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        return delegate.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        delegate.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        return delegate.deleteData(key);
    }
}
