package weather;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Delivers messages to subscribers in the same process. Used by tests and the offline demo. */
public final class InMemoryBroker implements MessageBroker {
    private final Map<String, List<Consumer<String>>> handlers = new HashMap<>();

    @Override
    public synchronized void subscribe(String topic, Consumer<String> handler) {
        handlers.computeIfAbsent(topic, k -> new ArrayList<>()).add(handler);
    }

    @Override
    public void publish(String topic, String value) {
        List<Consumer<String>> targets;
        synchronized (this) {
            targets = List.copyOf(handlers.getOrDefault(topic, List.of()));
        }
        for (Consumer<String> handler : targets) handler.accept(value);
    }
}
