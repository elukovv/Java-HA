package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.cache.CachePolicies;
import org.example.dataservice.cache.CachingDataServiceDecorator;
import org.example.dataservice.decorator.DataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CachingTest {
    private final CountingDataService delegate = new CountingDataService();

    @Test
    void secondSearchUsesCacheFilledByFirstSearch() {
        delegate.storage.saveData("key", "value");
        DataService service = new CachingDataServiceDecorator(delegate, CachePolicies.presentResultsOnly());
        Optional<String> first = service.findDataByKey("key");
        assertEquals(Optional.of("value"), first);
        assertSame(first, service.findDataByKey("key"));
        assertEquals(1, delegate.finds);
    }

    @Test
    void customPolicyReceivesKeyAndResultAndCanDeclineCaching() {
        Optional<String> result = Optional.of("значение");
        List<String> requestedKeys = new ArrayList<>();
        DataService storage = new DataServiceDecorator(delegate) {
            @Override
            public Optional<String> findDataByKey(String key) {
                requestedKeys.add(key);
                return result;
            }
        };
        DataService service = new CachingDataServiceDecorator(storage, (key, found) -> {
            assertEquals("ключ", key);
            assertSame(result, found);
            return false;
        });

        assertSame(result, service.findDataByKey("ключ"));
        assertSame(result, service.findDataByKey("ключ"));
        assertEquals(List.of("ключ", "ключ"), requestedKeys);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void policyControlsCachingOfMissingValues(boolean cacheMissing) {
        DataService service = new CachingDataServiceDecorator(delegate,
                cacheMissing ? CachePolicies.allResults() : CachePolicies.presentResultsOnly());
        assertEquals(Optional.empty(), service.findDataByKey("missing"));
        assertEquals(Optional.empty(), service.findDataByKey("missing"));
        assertEquals(cacheMissing ? 1 : 2, delegate.finds);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void saveUpdatesCacheAndEitherDeleteResultInvalidatesIt(boolean keyExists) {
        DataService service = new CachingDataServiceDecorator(delegate, CachePolicies.allResults());
        assertEquals(Optional.empty(), service.findDataByKey("key"));
        service.saveData("key", "new");
        assertEquals(Optional.of("new"), service.findDataByKey("key"));
        assertEquals(Optional.of("new"), delegate.storage.findDataByKey("key"));
        assertEquals(1, delegate.finds);
        if (!keyExists) {
            delegate.storage.deleteData("key");
        }
        assertEquals(keyExists, service.deleteData("key"));
        assertEquals(Optional.empty(), service.findDataByKey("key"));
        assertEquals(2, delegate.finds);
    }

    @Test
    void failedMutationsPreserveCachedValueAndOriginalException() {
        DataService service = new CachingDataServiceDecorator(delegate, CachePolicies.allResults());
        service.saveData("key", "old");
        delegate.failure = new IllegalStateException("Ошибка делегата");

        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.saveData("key", "new")));
        assertEquals(Optional.of("old"), service.findDataByKey("key"));
        assertSame(delegate.failure, assertThrows(IllegalStateException.class, () -> service.deleteData("key")));
        assertEquals(Optional.of("old"), service.findDataByKey("key"));
        assertEquals(0, delegate.finds);
    }

    @Test
    void nullOptionalIsRejectedBeforeCallingPolicy() {
        DataService broken = new DataServiceDecorator(delegate) {
            @Override
            public Optional<String> findDataByKey(String key) {
                return null;
            }
        };
        DataService service = new CachingDataServiceDecorator(broken, (key, result) -> fail("Вызвана стратегия кэширования"));
        assertThrows(NullPointerException.class, () -> service.findDataByKey("key"));
    }
}
