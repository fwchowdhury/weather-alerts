package weather;

import java.util.List;

/** A user's request to be alerted for a city. The alert rule is built from its own fields. */
public record Subscription(String id, String city, double lat, double lon,
                           double tempAboveC, double windAboveKph) {
    public AlertRule rule() {
        return new AnyOf(List.of(new TemperatureAbove(tempAboveC), new WindAbove(windAboveKph)));
    }
}
