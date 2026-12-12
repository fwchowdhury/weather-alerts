package weather;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/** Facade pattern: one entry point for the REST API and the scheduler. */
public final class WeatherAlertFacade {
    private final Repository<Subscription, String> subscriptions;
    private final IngestionService ingestion;
    private final NotificationService notifier;

    public WeatherAlertFacade(Repository<Subscription, String> subscriptions,
                              IngestionService ingestion, NotificationService notifier) {
        this.subscriptions = subscriptions;
        this.ingestion = ingestion;
        this.notifier = notifier;
    }

    public Subscription subscribe(String city, double lat, double lon, double tempAboveC, double windAboveKph) {
        if (city == null || city.isBlank()) throw new IllegalArgumentException("city is required");
        Subscription s = new Subscription(UUID.randomUUID().toString(), city, lat, lon, tempAboveC, windAboveKph);
        subscriptions.save(s);
        return s;
    }

    public List<Subscription> subscriptions() { return subscriptions.findAll(); }

    public void unsubscribe(String id) {
        subscriptions.findById(id).orElseThrow(() -> new NoSuchElementException("no subscription " + id));
        subscriptions.delete(id);
    }

    public void pollOnce() { ingestion.pollOnce(); }

    public List<Alert> delivered() { return notifier.delivered(); }
}
