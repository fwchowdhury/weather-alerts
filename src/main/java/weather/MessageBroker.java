package weather;

import java.util.function.Consumer;

/**
 * Observer pattern (publish and subscribe). Services talk only through this interface.
 * InMemoryBroker runs in one process. KafkaBroker runs over Apache Kafka.
 */
public interface MessageBroker {
    void publish(String topic, String value);
    void subscribe(String topic, Consumer<String> handler);
}
