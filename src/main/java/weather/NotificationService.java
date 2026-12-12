package weather;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Service: receives alerts and records them as delivered. A real version would send email or push. */
public final class NotificationService {
    private final List<Alert> delivered = new CopyOnWriteArrayList<>();

    public NotificationService(MessageBroker broker) {
        broker.subscribe(Topics.ALERTS, msg -> delivered.add(Messages.decodeAlert(msg)));
    }

    public List<Alert> delivered() { return List.copyOf(delivered); }
}
