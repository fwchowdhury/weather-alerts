package weather;

/** Service: consumes readings, applies each matching subscription's rule, and publishes alerts. */
public final class RulesService {
    public RulesService(Repository<Subscription, String> subscriptions, MessageBroker broker, AlertFactory factory) {
        broker.subscribe(Topics.READINGS, msg -> onReading(msg, subscriptions, broker, factory));
    }

    private static void onReading(String msg, Repository<Subscription, String> subscriptions,
                                  MessageBroker broker, AlertFactory factory) {
        Reading reading = Messages.decodeReading(msg);
        for (Subscription s : subscriptions.findAll()) {
            if (!s.city().equals(reading.city())) continue;
            s.rule().evaluate(reading).ifPresent(message ->
                    broker.publish(Topics.ALERTS, Messages.encodeAlert(factory.create(s, message))));
        }
    }
}
