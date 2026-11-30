package org.example.dataservice.event;

import java.util.Objects;
import java.util.Optional;

public record DataEvent(DataOperation operation, String key, Optional<String> value) {
    public DataEvent {
        Objects.requireNonNull(operation);
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        if (operation == DataOperation.SAVED && value.isEmpty()) {
            throw new IllegalArgumentException("Для события сохранения требуется значение");
        }
        if (operation == DataOperation.DELETED && value.isPresent()) {
            throw new IllegalArgumentException("У события удаления не должно быть значения");
        }
    }
}
