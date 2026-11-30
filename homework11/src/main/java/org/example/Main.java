package org.example;

import org.example.dataservice.api.DataService;
import org.example.dataservice.cache.CachePolicies;
import org.example.dataservice.cache.CachingDataServiceDecorator;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.LoggingDataServiceDecorator;
import org.example.dataservice.decorator.MetricsDataServiceDecorator;
import org.example.dataservice.decorator.ValidationDataServiceDecorator;
import org.example.dataservice.event.ObservableDataServiceDecorator;
import org.example.dataservice.sink.LogSink;
import org.example.dataservice.sink.MetricSink;

import java.util.function.LongSupplier;

public class Main {
    public static void main(String[] args) {
        LogSink logSink = System.out::println;
        MetricSink metricSink = (operation, elapsedNanos) -> {
            String operationName = switch (operation) {
                case "find" -> "Поиск";
                case "save" -> "Сохранение";
                case "delete" -> "Удаление";
                default -> operation;
            };
            System.out.println(operationName + " — " + elapsedNanos + " нс");
        };

        ObservableDataServiceDecorator observable = createObservable();
        observable.addListener(event -> {
            switch (event.operation()) {
                case SAVED -> System.out.println("Сохранено значение для ключа " + event.key()
                        + " — " + event.value().orElseThrow());
                case DELETED -> System.out.println("Удалено значение для ключа " + event.key());
            }
        });

        DataService service = decorate(observable, System::nanoTime, metricSink, logSink);
        service.saveData("город", "Москва");
        service.findDataByKey("город");
        service.deleteData("город");
    }

    static ObservableDataServiceDecorator createObservable() {
        return new ObservableDataServiceDecorator(
                new CachingDataServiceDecorator(new InMemoryDataService(), CachePolicies.presentResultsOnly()));
    }

    static DataService decorate(ObservableDataServiceDecorator observable, LongSupplier nanoTime,
                                MetricSink metricSink, LogSink logSink) {
        return new ValidationDataServiceDecorator(
                new LoggingDataServiceDecorator(
                        new MetricsDataServiceDecorator(observable, nanoTime, metricSink),
                        logSink));
    }
}
