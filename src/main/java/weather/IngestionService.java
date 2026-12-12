package weather;

import java.util.HashSet;
import java.util.Set;

/** Service: fetches weather for each subscribed city once and publishes the readings. */
public final class IngestionService {
    private final WeatherSource source;
    private final Repository<Subscription, String> subscriptions;
    private final MessageBroker broker;

    public IngestionService(WeatherSource source, Repository<Subscription, String> subscriptions, MessageBroker broker) {
        this.source = source;
        this.subscriptions = subscriptions;
        this.broker = broker;
    }

    public void pollOnce() {
        Set<String> seen = new HashSet<>();
        for (Subscription s : subscriptions.findAll()) {
            if (!seen.add(s.city())) continue;
            Reading reading = source.current(s.city(), s.lat(), s.lon());
            broker.publish(Topics.READINGS, Messages.encodeReading(reading));
        }
    }
}
