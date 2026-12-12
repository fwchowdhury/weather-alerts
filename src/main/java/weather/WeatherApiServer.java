package weather;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.StringJoiner;

/** Our own REST API. It parses requests, calls the facade, and writes JSON. */
public final class WeatherApiServer implements AutoCloseable {
    private final HttpServer server;
    private final WeatherAlertFacade facade;

    public WeatherApiServer(WeatherAlertFacade facade, int port) throws IOException {
        this.facade = facade;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.server.createContext("/", this::route);
    }

    public void start() { server.start(); }
    public int port() { return server.getAddress().getPort(); }
    @Override public void close() { server.stop(0); }

    private void route(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        try {
            if (method.equals("GET") && path.equals("/subscriptions")) {
                send(ex, 200, subscriptionsJson(facade.subscriptions()));
            } else if (method.equals("POST") && path.equals("/subscriptions")) {
                var s = facade.subscribe(required(q, "city"), dbl(q, "lat"), dbl(q, "lon"),
                        dbl(q, "tempAboveC"), dbl(q, "windAboveKph"));
                send(ex, 201, "{\"id\":\"" + esc(s.id()) + "\"}");
            } else if (method.equals("DELETE") && path.equals("/subscriptions")) {
                facade.unsubscribe(required(q, "id"));
                send(ex, 200, "{\"status\":\"removed\"}");
            } else if (method.equals("POST") && path.equals("/poll")) {
                facade.pollOnce();
                send(ex, 200, "{\"status\":\"polled\"}");
            } else if (method.equals("GET") && path.equals("/alerts")) {
                send(ex, 200, alertsJson(facade.delivered()));
            } else {
                send(ex, 404, "{\"error\":\"not found\"}");
            }
        } catch (IllegalArgumentException e) {
            send(ex, 400, "{\"error\":\"" + esc(e.getMessage()) + "\"}");
        } catch (IllegalStateException e) {
            send(ex, 502, "{\"error\":\"" + esc(e.getMessage()) + "\"}");
        } catch (NoSuchElementException e) {
            send(ex, 404, "{\"error\":\"" + esc(e.getMessage()) + "\"}");
        }
    }

    private static String required(Map<String, String> q, String key) {
        String v = q.get(key);
        if (v == null || v.isBlank()) throw new IllegalArgumentException("missing parameter: " + key);
        return v;
    }

    private static double dbl(Map<String, String> q, String key) {
        return Double.parseDouble(required(q, key));
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> out = new HashMap<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String k = eq < 0 ? pair : pair.substring(0, eq);
            String v = eq < 0 ? "" : pair.substring(eq + 1);
            out.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return out;
    }

    private static String subscriptionsJson(List<Subscription> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Subscription s : list) {
            j.add("{\"id\":\"" + esc(s.id()) + "\",\"city\":\"" + esc(s.city())
                    + "\",\"tempAboveC\":" + s.tempAboveC() + ",\"windAboveKph\":" + s.windAboveKph() + "}");
        }
        return j.toString();
    }

    private static String alertsJson(List<Alert> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Alert a : list) {
            j.add("{\"subscriptionId\":\"" + esc(a.subscriptionId()) + "\",\"city\":\"" + esc(a.city())
                    + "\",\"message\":\"" + esc(a.message()) + "\"}");
        }
        return j.toString();
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void send(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
