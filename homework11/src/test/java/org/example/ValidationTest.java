package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.decorator.ValidationDataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
    private final CountingDataService delegate = new CountingDataService();
    private final DataService service = new ValidationDataServiceDecorator(delegate);

    @Test
    void nullInputsAreRejectedBeforeDelegation() {
        assertThrows(NullPointerException.class, () -> service.findDataByKey(null));
        assertThrows(NullPointerException.class, () -> service.saveData(null, "value"));
        assertThrows(NullPointerException.class, () -> service.deleteData(null));
        assertThrows(NullPointerException.class, () -> service.saveData("key", null));
        assertNoCalls();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankInputsAreRejectedBeforeDelegation(String blank) {
        assertThrows(IllegalArgumentException.class, () -> service.findDataByKey(blank));
        assertThrows(IllegalArgumentException.class, () -> service.saveData(blank, "value"));
        assertThrows(IllegalArgumentException.class, () -> service.deleteData(blank));
        assertThrows(IllegalArgumentException.class, () -> service.saveData("key", blank));
        assertNoCalls();
    }

    @Test
    void accepts1000CharactersAndRejects1001() {
        String valid = "a".repeat(1000);
        service.saveData("key", valid);
        assertThrows(IllegalArgumentException.class, () -> service.saveData("key", "a".repeat(1001)));
        assertEquals(1, delegate.saves);
        assertEquals(Optional.of(valid), delegate.storage.findDataByKey("key"));
    }

    private void assertNoCalls() {
        assertEquals(0, delegate.finds);
        assertEquals(0, delegate.saves);
        assertEquals(0, delegate.deletes);
    }
}
