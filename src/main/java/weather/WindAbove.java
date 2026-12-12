package weather;

import java.util.Optional;

public record WindAbove(double limitKph) implements AlertRule {
    @Override
    public Optional<String> evaluate(Reading r) {
        return r.windKph() > limitKph
                ? Optional.of("wind " + r.windKph() + " km/h is above " + limitKph + " km/h")
                : Optional.empty();
    }
}
