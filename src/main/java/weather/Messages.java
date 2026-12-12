package weather;

/** Turns readings and alerts into tab-separated strings for the broker, and back. */
public final class Messages {
    private static final String SEP = "\t";

    private Messages() {}

    public static String encodeReading(Reading r) {
        return String.join(SEP, r.city(), Double.toString(r.tempC()), Double.toString(r.windKph()), r.observedAt());
    }

    public static Reading decodeReading(String s) {
        String[] p = s.split(SEP, -1);
        return new Reading(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3]);
    }

    public static String encodeAlert(Alert a) {
        return String.join(SEP, a.subscriptionId(), a.city(), a.message());
    }

    public static Alert decodeAlert(String s) {
        String[] p = s.split(SEP, -1);
        return new Alert(p[0], p[1], p[2]);
    }
}
