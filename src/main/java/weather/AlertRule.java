package weather;

import java.util.Optional;

/** Strategy pattern: each rule decides on its own whether a reading should alert. */
public interface AlertRule {
    Optional<String> evaluate(Reading reading);
}
