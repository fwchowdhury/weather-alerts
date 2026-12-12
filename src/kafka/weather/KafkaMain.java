package weather;

import java.io.IOException;

/** Same services, but every message goes through Apache Kafka. Set KAFKA_BOOTSTRAP to change the broker. */
public final class KafkaMain {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8081;
        String bootstrap = System.getenv().getOrDefault("KAFKA_BOOTSTRAP", "localhost:9092");
        KafkaBroker broker = new KafkaBroker(bootstrap, "weather-app");
        WeatherAlertFacade facade = Wiring.build(broker, new OpenMeteoAdapter());
        new WeatherApiServer(facade, port).start();
        System.out.println("Weather API on port " + port + ", broker " + bootstrap);
    }
}
