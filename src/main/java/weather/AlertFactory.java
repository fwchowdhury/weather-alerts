package weather;

/** Factory pattern: the one place that builds an Alert from a subscription and a message. */
public final class AlertFactory {
    public Alert create(Subscription subscription, String message) {
        return new Alert(subscription.id(), subscription.city(), message);
    }
}
