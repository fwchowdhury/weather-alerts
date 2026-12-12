package weather;

/** Composition root: builds the services and connects them through one broker. */
public final class Wiring {
    private Wiring() {}

    public static WeatherAlertFacade build(MessageBroker broker, WeatherSource source) {
        Repository<Subscription, String> subscriptions = new InMemoryRepository<>(Subscription::id);
        new RulesService(subscriptions, broker, new AlertFactory());
        NotificationService notifier = new NotificationService(broker);
        IngestionService ingestion = new IngestionService(source, subscriptions, broker);
        return new WeatherAlertFacade(subscriptions, ingestion, notifier);
    }
}
