package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.DataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DataServiceTest {
    @Test
    void storageSavesReplacesFindsAndDeletes() {
        DataService storage = new InMemoryDataService();
        assertEquals(Optional.empty(), storage.findDataByKey("key"));
        storage.saveData("key", "first");
        assertEquals(Optional.of("first"), storage.findDataByKey("key"));
        assertEquals(Optional.empty(), new InMemoryDataService().findDataByKey("key"));

        storage.saveData("key", "");
        assertEquals(Optional.of(""), storage.findDataByKey("key"));
        assertTrue(storage.deleteData("key"));
        assertEquals(Optional.empty(), storage.findDataByKey("key"));
        assertFalse(storage.deleteData("key"));
    }

    @Test
    void storageAndDecoratorRejectNull() {
        DataService storage = new InMemoryDataService();
        assertThrows(NullPointerException.class, () -> storage.findDataByKey(null));
        assertThrows(NullPointerException.class, () -> storage.deleteData(null));
        assertThrows(NullPointerException.class, () -> storage.saveData(null, "value"));
        assertThrows(NullPointerException.class, () -> storage.saveData("key", null));
        assertThrows(NullPointerException.class, () -> new DataServiceDecorator(null) {});
    }
}
