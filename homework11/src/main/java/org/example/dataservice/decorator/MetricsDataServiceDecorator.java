package org.example.dataservice.decorator;

import org.example.dataservice.api.DataService;
import org.example.dataservice.sink.MetricSink;

import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class MetricsDataServiceDecorator extends DataServiceDecorator {
    private final LongSupplier nanoTime;
    private final MetricSink metricSink;

    public MetricsDataServiceDecorator(DataService delegate, LongSupplier nanoTime, MetricSink metricSink) {
        super(delegate);
        this.nanoTime = Objects.requireNonNull(nanoTime);
        this.metricSink = Objects.requireNonNull(metricSink);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        return measure("find", () -> delegate.findDataByKey(key));
    }

    @Override
    public void saveData(String key, String data) {
        measure("save", () -> {
            delegate.saveData(key, data);
            return null;
        });
    }

    @Override
    public boolean deleteData(String key) {
        return measure("delete", () -> delegate.deleteData(key));
    }

    private <T> T measure(String operation, Supplier<T> call) {
        long start = nanoTime.getAsLong();
        boolean completed = false;
        try {
            T result = call.get();
            completed = true;
            return result;
        } finally {
            try {
                metricSink.record(operation, nanoTime.getAsLong() - start);
            } catch (RuntimeException | Error metricError) {
                // Ошибка метрик не должна заменить исключение делегата.
                if (completed) {
                    throw metricError;
                }
            }
        }
    }
}
