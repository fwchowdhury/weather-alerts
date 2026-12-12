package weather;

/** One current-weather observation for a city. */
public record Reading(String city, double tempC, double windKph, String observedAt) {}
