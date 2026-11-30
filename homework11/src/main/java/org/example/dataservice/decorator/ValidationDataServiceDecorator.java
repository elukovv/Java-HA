package org.example.dataservice.decorator;

import org.example.dataservice.api.DataService;

import java.util.Objects;
import java.util.Optional;

public final class ValidationDataServiceDecorator extends DataServiceDecorator {
    public ValidationDataServiceDecorator(DataService delegate) {
        super(delegate);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        validateKey(key);
        return delegate.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        validateKey(key);
        Objects.requireNonNull(data, "Значение не может быть null");
        if (data.isBlank()) {
            throw new IllegalArgumentException("Значение не может быть пустым или состоять только из пробельных символов");
        }
        if (data.length() > 1000) {
            throw new IllegalArgumentException("Длина значения не должна превышать 1000 символов");
        }
        delegate.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        validateKey(key);
        return delegate.deleteData(key);
    }

    private void validateKey(String key) {
        Objects.requireNonNull(key, "Ключ не может быть null");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Ключ не может быть пустым или состоять только из пробельных символов");
        }
    }
}
