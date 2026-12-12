package weather;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adapter pattern: converts the Open-Meteo HTTP response into our Reading type.
 * Open-Meteo is free and needs no API key.
 */
public final class OpenMeteoAdapter implements WeatherSource {
    private static final Pattern TIME = Pattern.compile("\"time\":\"([^\"]+)\"");
    private static final Pattern TEMP = Pattern.compile("\"temperature_2m\":(-?[0-9.]+)");
    private static final Pattern WIND = Pattern.compile("\"wind_speed_10m\":(-?[0-9.]+)");

    private final HttpClient http;
    private final String baseUrl;

    public OpenMeteoAdapter(HttpClient http, String baseUrl) {
        this.http = http;
        this.baseUrl = baseUrl;
    }

    public OpenMeteoAdapter() {
        this(HttpClient.newHttpClient(), "https://api.open-meteo.com");
    }

    @Override
    public Reading current(String city, double lat, double lon) {
        String url = baseUrl + "/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,wind_speed_10m";
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new IllegalStateException("weather API returned " + res.statusCode());
            return parse(city, res.body());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while calling weather API", e);
        }
    }

    /** Reads only the "current" block, so the units block is never mistaken for data. */
    static Reading parse(String city, String json) {
        int start = json.indexOf("\"current\":{");
        if (start < 0) throw new IllegalStateException("no current block in weather response");
        String block = json.substring(start);
        Matcher t = TIME.matcher(block);
        Matcher temp = TEMP.matcher(block);
        Matcher wind = WIND.matcher(block);
        if (!t.find() || !temp.find() || !wind.find()) throw new IllegalStateException("missing fields in weather response");
        return new Reading(city, Double.parseDouble(temp.group(1)), Double.parseDouble(wind.group(1)), t.group(1));
    }
}
