package weather;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Unit tests, pipeline tests, and HTTP acceptance tests. No network needed. Run: java -cp out weather.WeatherTests */
public final class WeatherTests {
    private static int passed = 0;
    private static int failed = 0;

    // A fixed fake weather source: every city is 35C with 10 km/h wind.
    private static final WeatherSource HOT = (city, lat, lon) -> new Reading(city, 35.0, 10.0, "2026-12-11T18:00");

    public static void main(String[] args) {
        run("temperature rule fires above its limit", () -> check(
                new TemperatureAbove(30).evaluate(new Reading("LA", 35, 0, "t")).isPresent(), "should fire"));
        run("temperature rule stays quiet below its limit", () -> check(
                new TemperatureAbove(30).evaluate(new Reading("LA", 20, 0, "t")).isEmpty(), "should not fire"));
        run("composite returns the second rule when the first is quiet", () -> {
            AnyOf rules = new AnyOf(List.of(new TemperatureAbove(30), new WindAbove(40)));
            String msg = rules.evaluate(new Reading("LA", 20, 50, "t")).orElseThrow();
            check(msg.startsWith("wind"), "message was: " + msg);
        });
        run("Open-Meteo adapter reads the current block, not the units block", () -> {
            String json = "{\"latitude\":34.0,\"current_units\":{\"time\":\"iso8601\",\"temperature_2m\":\"°C\","
                    + "\"wind_speed_10m\":\"km/h\"},\"current\":{\"time\":\"2026-12-11T18:00\",\"interval\":900,"
                    + "\"temperature_2m\":21.5,\"wind_speed_10m\":12.0}}";
            Reading r = OpenMeteoAdapter.parse("LA", json);
            eq(21.5, r.tempC(), "temp");
            eq(12.0, r.windKph(), "wind");
            eq("2026-12-11T18:00", r.observedAt(), "time");
        });
        run("reading survives encode and decode", () -> {
            Reading r = new Reading("Los Angeles", 21.5, 12.0, "2026-12-11T18:00");
            eq(r, Messages.decodeReading(Messages.encodeReading(r)), "round trip");
        });
        run("pipeline sends an alert when a rule fires", () -> {
            InMemoryBroker broker = new InMemoryBroker();
            WeatherAlertFacade f = Wiring.build(broker, HOT);
            f.subscribe("Los Angeles", 34.05, -118.24, 30, 40);
            f.pollOnce();
            eq(1, f.delivered().size(), "alerts delivered");
            check(f.delivered().get(0).message().contains("temperature"), "alert text");
        });
        run("pipeline stays silent when no rule fires", () -> {
            WeatherAlertFacade f = Wiring.build(new InMemoryBroker(), (c, la, lo) -> new Reading(c, 20, 5, "t"));
            f.subscribe("Los Angeles", 34.05, -118.24, 30, 40);
            f.pollOnce();
            eq(0, f.delivered().size(), "alerts delivered");
        });
        run("unsubscribed city gets no alert", () -> {
            WeatherAlertFacade f = Wiring.build(new InMemoryBroker(), HOT);
            f.subscribe("Los Angeles", 34.05, -118.24, 30, 40);
            var other = f.subscribe("Denver", 39.7, -104.9, 99, 99);
            f.unsubscribe(other.id());
            f.pollOnce();
            eq(1, f.delivered().size(), "only LA alerts");
        });

        run("acceptance: REST subscribe, poll, read alerts, unsubscribe", WeatherTests::acceptanceFlow);

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void acceptanceFlow() throws Exception {
        WeatherAlertFacade facade = Wiring.build(new InMemoryBroker(), HOT);
        try (WeatherApiServer server = new WeatherApiServer(facade, 0)) {
            server.start();
            String base = "http://127.0.0.1:" + server.port();
            HttpClient http = HttpClient.newHttpClient();

            HttpResponse<String> created = call(http, "POST", base + "/subscriptions?city=" + enc("Los Angeles")
                    + "&lat=34.05&lon=-118.24&tempAboveC=30&windAboveKph=40");
            eq(201, created.statusCode(), "subscribe status");
            Matcher id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(created.body());
            check(id.find(), "response includes id");

            eq(200, call(http, "POST", base + "/poll").statusCode(), "poll status");

            String alerts = call(http, "GET", base + "/alerts").body();
            check(alerts.contains("Los Angeles") && alerts.contains("temperature"), "alert delivered: " + alerts);

            eq(200, call(http, "DELETE", base + "/subscriptions?id=" + id.group(1)).statusCode(), "delete status");
            eq("[]", call(http, "GET", base + "/subscriptions").body(), "no subscriptions left");
            eq(400, call(http, "POST", base + "/subscriptions?city=X&lat=abc&lon=1&tempAboveC=1&windAboveKph=1").statusCode(),
                    "bad number is rejected");
        }
    }

    // ---------- helpers ----------

    private static HttpResponse<String> call(HttpClient http, String method, String url) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url));
        HttpRequest req = (method.equals("GET") ? b.GET() : b.method(method, HttpRequest.BodyPublishers.noBody())).build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private interface Body { void run() throws Exception; }

    private static void run(String name, Body t) {
        try {
            t.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + " -> " + e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void eq(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }
}
