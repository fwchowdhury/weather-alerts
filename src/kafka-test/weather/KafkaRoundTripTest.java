package weather;

import java.util.UUID;

/**
 * Round-trip test over a real Kafka broker. A reading goes out to weather.readings,
 * the rules service picks it up, and an alert comes back through weather.alerts.
 * Needs a broker at KAFKA_BOOTSTRAP (default localhost:9092).
 * Run: java -cp out:lib/kafka-clients-3.7.0.jar:lib/slf4j-api-2.0.9.jar weather.KafkaRoundTripTest
 */
public final class KafkaRoundTripTest {
    public static void main(String[] args) throws Exception {
        String bootstrap = System.getenv().getOrDefault("KAFKA_BOOTSTRAP", "localhost:9092");
        WeatherSource hot = (city, lat, lon) -> new Reading(city, 35.0, 10.0, "2026-12-11T23:00");

        // A unique consumer group keeps this test separate from any running app.
        try (KafkaBroker broker = new KafkaBroker(bootstrap, "weather-test-" + UUID.randomUUID())) {
            WeatherAlertFacade facade = Wiring.build(broker, hot);
            facade.subscribe("Los Angeles", 34.05, -118.24, 30, 500);

            Thread.sleep(5000); // give the consumers time to join before publishing
            facade.pollOnce();

            long deadline = System.currentTimeMillis() + 20_000;
            while (facade.delivered().isEmpty() && System.currentTimeMillis() < deadline) {
                Thread.sleep(500);
            }

            if (facade.delivered().size() != 1) {
                throw new AssertionError("expected 1 alert, got " + facade.delivered().size());
            }
            String message = facade.delivered().get(0).message();
            if (!message.contains("temperature")) {
                throw new AssertionError("unexpected alert: " + message);
            }
            System.out.println("PASS Kafka round trip: " + message);
        }
    }
}
