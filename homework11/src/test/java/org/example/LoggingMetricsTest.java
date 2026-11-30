package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.decorator.LoggingDataServiceDecorator;
import org.example.dataservice.decorator.MetricsDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class LoggingMetricsTest {
    private final CountingDataService delegate = new CountingDataService();
    private final List<String> messages = new ArrayList<>();

    @Test
    void loggingUsesActualResultsAndKeepsThem() {
        DataService service = new LoggingDataServiceDecorator(delegate, messages::add);
        assertEquals(Optional.empty(), service.findDataByKey("key"));
        service.saveData("key", "value");
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
        assertTrue(service.deleteData("key"));
        assertFalse(service.deleteData("key"));

        assertEquals(List.of("find key=key found=false", "save key=key", "find key=key found=true",
                "delete key=key deleted=true", "delete key=key deleted=false"), messages);
    }

    @Test
    void loggingSkipsFailedCalls() {
        DataService service = new LoggingDataServiceDecorator(delegate, messages::add);
        delegate.failure = new IllegalStateException("Ошибка делегата");
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.findDataByKey("key")));
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.saveData("key", "value")));
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.deleteData("key")));
        assertTrue(messages.isEmpty());
    }

    @Test
    void metricsRecordSuccessfulAndFailedOperations() {
        AtomicLong clock = new AtomicLong(10);
        List<Integer> callsAtClockRead = new ArrayList<>();
        DataService service = new MetricsDataServiceDecorator(delegate, () -> {
            callsAtClockRead.add(delegate.finds + delegate.saves + delegate.deletes);
            return clock.getAndAdd(7);
        }, (name, elapsed) -> messages.add(name + "=" + elapsed));
        service.saveData("key", "value");
        assertEquals(Optional.of("value"), service.findDataByKey("key"));
        assertTrue(service.deleteData("key"));

        delegate.failure = new IllegalStateException("Ошибка делегата");
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.findDataByKey("key")));

        assertEquals(List.of("save=7", "find=7", "delete=7", "find=7"), messages);
        assertEquals(List.of(0, 1, 1, 2, 2, 3, 3, 4), callsAtClockRead);
    }

    @Test
    void metricsFailureDoesNotReplaceDelegateFailure() {
        delegate.failure = new IllegalStateException("Ошибка делегата");
        DataService service = new MetricsDataServiceDecorator(delegate, () -> 0, (name, elapsed) -> {
            throw new IllegalArgumentException("Ошибка записи метрики");
        });

        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.findDataByKey("key")));
    }
}
