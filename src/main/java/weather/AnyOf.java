package weather;

import java.util.List;
import java.util.Optional;

/** Composite pattern: a group of rules that is itself a rule. Returns the first rule that fires. */
public record AnyOf(List<AlertRule> rules) implements AlertRule {
    @Override
    public Optional<String> evaluate(Reading reading) {
        for (AlertRule rule : rules) {
            Optional<String> message = rule.evaluate(reading);
            if (message.isPresent()) return message;
        }
        return Optional.empty();
    }
}
