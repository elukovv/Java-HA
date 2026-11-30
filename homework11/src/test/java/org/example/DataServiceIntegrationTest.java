package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.event.DataEvent;
import org.example.dataservice.event.DataOperation;
import org.example.dataservice.event.ObservableDataServiceDecorator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class DataServiceIntegrationTest {
    private final List<String> logs = new ArrayList<>();
    private final List<String> metrics = new ArrayList<>();
    private final List<DataEvent> events = new ArrayList<>();
    private DataService service;

    @BeforeEach
    void setUp() {
        ObservableDataServiceDecorator observable = Main.createObservable();
        observable.addListener(events::add);
        AtomicLong clock = new AtomicLong();
        service = Main.decorate(observable, () -> clock.getAndAdd(5),
                (operation, elapsed) -> metrics.add(operation + "=" + elapsed), logs::add);
    }

    @Test
    void validSaveProducesOneLogMetricAndEvent() {
        service.saveData("key", "value");

        assertEquals(List.of("save key=key"), logs);
        assertEquals(List.of("save=5"), metrics);
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "key", Optional.of("value"))), events);
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
    }

    @Test
    void invalidSaveStopsBeforeLogMetricsAndEvents() {
        assertThrows(IllegalArgumentException.class, () -> service.saveData("key", " "));

        assertTrue(logs.isEmpty());
        assertTrue(metrics.isEmpty());
        assertTrue(events.isEmpty());
        assertEquals(Optional.empty(), service.findDataByKey("key"));
    }

    @Test
    void successfulDeletePublishesEventAndClearsCachedValue() {
        service.saveData("key", "value");
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
        assertTrue(service.deleteData("key"));
        assertEquals(Optional.empty(), service.findDataByKey("key"));

        assertEquals(List.of(
                new DataEvent(DataOperation.SAVED, "key", Optional.of("value")),
                new DataEvent(DataOperation.DELETED, "key", Optional.empty())), events);
    }
}
