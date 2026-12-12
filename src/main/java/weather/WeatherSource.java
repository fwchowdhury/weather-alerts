package weather;

/** Port: anything that can return the current weather for a place. */
@FunctionalInterface
public interface WeatherSource {
    Reading current(String city, double lat, double lon);
}
