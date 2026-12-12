package weather;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

/** Acceptance tests over HTTP for the first draft. Run: java -cp out weather.WeatherAppTest */
public class WeatherAppTest {
    static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        check("subscribe, poll, and see a temperature alert", () -> {
            reset(s -> new double[]{35, 10});
            call("POST", "/subscriptions?city=LA&lat=34&lon=-118&tempAboveC=30&windAboveKph=40");
            call("POST", "/poll");
            String alerts = call("GET", "/alerts").body();
            assertTrue(alerts.contains("temperature") && alerts.contains("LA"), alerts);
        });
        check("a quiet reading creates no alert", () -> {
            reset(s -> new double[]{20, 5});
            call("POST", "/subscriptions?city=LA&lat=34&lon=-118&tempAboveC=30&windAboveKph=40");
            call("POST", "/poll");
            assertTrue(call("GET", "/alerts").body().equals("[]"), "expected no alerts");
        });
        check("delete removes the subscription", () -> {
            reset(s -> new double[]{20, 5});
            String body = call("POST", "/subscriptions?city=LA&lat=34&lon=-118&tempAboveC=30&windAboveKph=40").body();
            String id = body.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");
            call("DELETE", "/subscriptions?id=" + id);
            assertTrue(call("GET", "/subscriptions").body().equals("[]"), "subscription still present");
        });

        System.out.println(passed + " passed, " + failed + " failed");
        WeatherApp.server.stop(0);
        if (failed > 0) System.exit(1);
    }

    static void reset(java.util.function.Function<Map<String, String>, double[]> fake) throws Exception {
        WeatherApp.subscriptions.clear();
        WeatherApp.alerts.clear();
        WeatherApp.fetcher = fake;
        if (WeatherApp.server != null) WeatherApp.server.stop(0);
        WeatherApp.start(0);
    }

    static HttpResponse<String> call(String method, String path) throws Exception {
        int port = WeatherApp.server.getAddress().getPort();
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
    }

    interface Body { void run() throws Exception; }

    static void check(String name, Body t) {
        try {
            t.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + " -> " + e);
        }
    }

    static void assertTrue(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
