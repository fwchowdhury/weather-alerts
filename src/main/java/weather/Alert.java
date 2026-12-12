package weather;

/** A rule that fired for one subscription. */
public record Alert(String subscriptionId, String city, String message) {}
