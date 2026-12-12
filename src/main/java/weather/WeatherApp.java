package weather;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** First draft: subscriptions, polling, rules, and alerts all live in one class. */
public class WeatherApp {
    static final List<Map<String, String>> subscriptions = new ArrayList<>();
    static final List<String> alerts = new ArrayList<>();   // "subscriptionId|city|message"
    static Function<Map<String, String>, double[]> fetcher = WeatherApp::fetchFromApi;
    static final Pattern TEMP = Pattern.compile("\"temperature_2m\":(-?[0-9.]+)");
    static final Pattern WIND = Pattern.compile("\"wind_speed_10m\":(-?[0-9.]+)");
    static HttpServer server;

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8081;
        start(port);
        System.out.println("Weather API on port " + server.getAddress().getPort());
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(WeatherApp::poll, 0, 60, TimeUnit.SECONDS);
    }

    static void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", WeatherApp::handle);
        server.start();
    }

    static double[] fetchFromApi(Map<String, String> s) {
        try {
            String url = "https://api.open-meteo.com/v1/forecast?latitude=" + s.get("lat")
                    + "&longitude=" + s.get("lon") + "&current=temperature_2m,wind_speed_10m";
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> res = client.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            Matcher t = TEMP.matcher(res.body());
            Matcher w = WIND.matcher(res.body());
            t.find();
            w.find();
            return new double[]{Double.parseDouble(t.group(1)), Double.parseDouble(w.group(1))};
        } catch (Exception e) {
            throw new RuntimeException("weather fetch failed: " + e.getMessage());
        }
    }

    static void poll() {
        for (Map<String, String> s : new ArrayList<>(subscriptions)) {
            double[] w = fetcher.apply(s);
            if (w[0] > Double.parseDouble(s.get("tempAboveC"))) {
                alerts.add(s.get("id") + "|" + s.get("city") + "|temperature " + w[0] + "C is above " + s.get("tempAboveC") + "C");
            }
            if (w[1] > Double.parseDouble(s.get("windAboveKph"))) {
                alerts.add(s.get("id") + "|" + s.get("city") + "|wind " + w[1] + " km/h is above " + s.get("windAboveKph") + " km/h");
            }
        }
    }

    static void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        Map<String, String> p = params(ex.getRequestURI().getRawQuery());
        int code = 200;
        String out;
        try {
            if (method.equals("GET") && path.equals("/subscriptions")) {
                out = subsJson();
            } else if (method.equals("POST") && path.equals("/subscriptions")) {
                Map<String, String> s = new HashMap<>();
                s.put("id", UUID.randomUUID().toString());
                for (String k : new String[]{"city", "lat", "lon", "tempAboveC", "windAboveKph"}) {
                    s.put(k, p.get(k));
                }
                subscriptions.add(s);
                code = 201;
                out = "{\"id\":\"" + s.get("id") + "\"}";
            } else if (method.equals("DELETE") && path.equals("/subscriptions")) {
                subscriptions.removeIf(s -> s.get("id").equals(p.get("id")));
                out = "{\"status\":\"removed\"}";
            } else if (method.equals("POST") && path.equals("/poll")) {
                poll();
                out = "{\"status\":\"polled\"}";
            } else if (method.equals("GET") && path.equals("/alerts")) {
                out = alertsJson();
            } else {
                code = 404;
                out = "{\"error\":\"not found\"}";
            }
        } catch (Exception e) {
            code = 400;
            out = "{\"error\":\"" + e.getMessage() + "\"}";
        }
        byte[] bytes = out.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    static String subsJson() {
        List<String> items = new ArrayList<>();
        for (Map<String, String> s : subscriptions) {
            items.add("{\"id\":\"" + s.get("id") + "\",\"city\":\"" + s.get("city")
                    + "\",\"tempAboveC\":" + s.get("tempAboveC") + ",\"windAboveKph\":" + s.get("windAboveKph") + "}");
        }
        return "[" + String.join(",", items) + "]";
    }

    static String alertsJson() {
        List<String> items = new ArrayList<>();
        for (String a : alerts) {
            String[] parts = a.split("\\|", 3);
            items.add("{\"subscriptionId\":\"" + parts[0] + "\",\"city\":\"" + parts[1] + "\",\"message\":\"" + parts[2] + "\"}");
        }
        return "[" + String.join(",", items) + "]";
    }

    static Map<String, String> params(String raw) {
        Map<String, String> out = new HashMap<>();
        if (raw == null) return out;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            out.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return out;
    }
}
