package org.example;

import org.example.dataservice.event.DataEvent;
import org.example.dataservice.event.DataOperation;
import org.example.dataservice.event.DataServiceListener;
import org.example.dataservice.event.ObservableDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ObservableTest {
    private final CountingDataService delegate = new CountingDataService();
    private final ObservableDataServiceDecorator service = new ObservableDataServiceDecorator(delegate);

    @Test
    void listenersReceiveEventsOnlyForSuccessfulChangesUntilUnsubscribed() {
        List<DataEvent> events = new ArrayList<>();
        DataServiceListener listener = events::add;
        assertTrue(service.addListener(listener));
        assertFalse(service.addListener(listener));
        assertThrows(NullPointerException.class, () -> service.addListener(null));
        assertThrows(NullPointerException.class, () -> service.removeListener(null));

        service.saveData("key", "value");
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
        assertTrue(service.deleteData("key"));
        assertFalse(service.deleteData("key"));

        assertTrue(service.removeListener(listener));
        assertFalse(service.removeListener(listener));
        service.saveData("key", "second");

        assertEquals(List.of(
                new DataEvent(DataOperation.SAVED, "key", Optional.of("value")),
                new DataEvent(DataOperation.DELETED, "key", Optional.empty())), events);
    }

    @Test
    void callbackChangesTakeEffectOnNextEventAndPreserveOrder() {
        List<String> calls = new ArrayList<>();
        DataServiceListener second = event -> calls.add("second");
        DataServiceListener third = event -> calls.add("third");
        service.addListener(event -> {
            calls.add("first");
            service.removeListener(second);
            service.addListener(third);
        });
        service.addListener(second);

        service.saveData("key", "first");
        assertEquals(List.of("first", "second"), calls);
        service.saveData("key", "second");
        assertEquals(List.of("first", "second", "first", "third"), calls);
    }

    @Test
    void failedDelegateMutationsDoNotPublishEvents() {
        List<DataEvent> events = new ArrayList<>();
        service.addListener(events::add);
        delegate.failure = new IllegalStateException("Ошибка делегата");
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.saveData("key", "value")));
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.deleteData("key")));
        assertTrue(events.isEmpty());
    }

    @Test
    void listenerExceptionReachesCallerAfterStorageChanges() {
        RuntimeException failure = new IllegalStateException("Ошибка подписчика");
        service.addListener(event -> {
            throw failure;
        });
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.saveData("key", "value")));
        assertEquals(Optional.of("value"), delegate.storage.findDataByKey("key"));
    }
}
