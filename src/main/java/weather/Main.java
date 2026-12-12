package weather;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Runs every service in one process with the in-memory broker, and polls Open-Meteo every 60 seconds. */
public final class Main {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8081;
        WeatherAlertFacade facade = Wiring.build(new InMemoryBroker(), new OpenMeteoAdapter());
        WeatherApiServer server = new WeatherApiServer(facade, port);
        server.start();
        ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
        timer.scheduleAtFixedRate(() -> {
            try {
                facade.pollOnce();
            } catch (RuntimeException e) {
                System.err.println("poll failed: " + e.getMessage());
            }
        }, 0, 60, TimeUnit.SECONDS);
        System.out.println("Weather API running on http://127.0.0.1:" + server.port());
    }
}
