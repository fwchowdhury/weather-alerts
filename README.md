# Weather Alerts (Part 2: Distributed)

Services talk through a message broker and a REST API. Java 21, JDK only for the core.

## Components

| Component | Role | Talks to |
| --- | --- | --- |
| Ingestion service | Calls the public weather API (Open-Meteo) per subscribed city | Publishes to `weather.readings` |
| Rules service | Applies each subscription's alert rule to readings | Consumes `weather.readings`, publishes to `weather.alerts` |
| Notification service | Records delivered alerts | Consumes `weather.alerts` |
| Subscription REST API | Create, list, and delete subscriptions; trigger a poll; read alerts | Facade over the repository |

## Setup and tests (offline)

    javac -d out $(find src/main src/test -name "*.java")
    java -cp out weather.WeatherTests      # 9 unit, pipeline, and HTTP acceptance tests

## Run in one process (calls the live Open-Meteo API)

    java -cp out weather.Main 8081

## Run over Apache Kafka

1. Start a broker, e.g. `docker run -p 9092:9092 apache/kafka:latest`.
2. Add kafka-clients 3.7.0 and slf4j-api 2.0.9 to `lib/`.
3. Compile and run `src/kafka/weather/*.java` with `weather.KafkaMain`.

The Kafka path was run end to end against `apache/kafka:latest` in Docker. The round-trip test is `src/kafka-test/weather/KafkaRoundTripTest.java`. Run it while the broker is up:

    javac -cp lib/kafka-clients-3.7.0.jar:lib/slf4j-api-2.0.9.jar -d out $(find src/main src/kafka src/kafka-test -name "*.java")
    java -cp out:lib/kafka-clients-3.7.0.jar:lib/slf4j-api-2.0.9.jar weather.KafkaRoundTripTest

## REST endpoints

| Method | Path | Parameters |
| --- | --- | --- |
| POST | /subscriptions | city, lat, lon, tempAboveC, windAboveKph |
| GET | /subscriptions | none |
| DELETE | /subscriptions | id |
| POST | /poll | none |
| GET | /alerts | none |

## Design patterns

| Pattern | Class(es) | Purpose |
| --- | --- | --- |
| Adapter | OpenMeteoAdapter, WeatherSource | Converts the public API response into our Reading type |
| Strategy | AlertRule, TemperatureAbove, WindAbove | Each alert rule is interchangeable |
| Composite | AnyOf | Groups rules and treats the group as one rule |
| Repository | Repository, InMemoryRepository | Subscriptions stored behind an interface |
| Factory | AlertFactory | Builds alerts from a subscription |
| Observer (publish/subscribe) | MessageBroker, InMemoryBroker, KafkaBroker | Services react to topics, not to each other |
| Facade | WeatherAlertFacade | One entry point for the REST API and scheduler |
