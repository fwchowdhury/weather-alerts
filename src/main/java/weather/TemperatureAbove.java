package weather;

import java.util.Optional;

public record TemperatureAbove(double limitC) implements AlertRule {
    @Override
    public Optional<String> evaluate(Reading r) {
        return r.tempC() > limitC
                ? Optional.of("temperature " + r.tempC() + "C is above " + limitC + "C")
                : Optional.empty();
    }
}
