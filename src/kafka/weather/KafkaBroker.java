package weather;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;

/**
 * MessageBroker backed by Apache Kafka. Needs kafka-clients on the classpath.
 * Each subscription gets its own consumer thread.
 */
public final class KafkaBroker implements MessageBroker, AutoCloseable {
    private final KafkaProducer<String, String> producer;
    private final String bootstrap;
    private final String groupId;
    private volatile boolean closed;

    public KafkaBroker(String bootstrap, String groupId) {
        this.bootstrap = bootstrap;
        this.groupId = groupId;
        Properties p = new Properties();
        p.put("bootstrap.servers", bootstrap);
        p.put("key.serializer", StringSerializer.class.getName());
        p.put("value.serializer", StringSerializer.class.getName());
        this.producer = new KafkaProducer<>(p);
    }

    @Override
    public void publish(String topic, String value) {
        producer.send(new ProducerRecord<>(topic, value));
    }

    @Override
    public void subscribe(String topic, Consumer<String> handler) {
        Properties p = new Properties();
        p.put("bootstrap.servers", bootstrap);
        p.put("group.id", groupId);
        p.put("key.deserializer", StringDeserializer.class.getName());
        p.put("value.deserializer", StringDeserializer.class.getName());
        p.put("auto.offset.reset", "earliest");
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(p);
        consumer.subscribe(List.of(topic));
        Thread thread = new Thread(() -> {
            while (!closed) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    handler.accept(record.value());
                }
            }
            consumer.close();
        }, "kafka-" + topic);
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void close() {
        closed = true;
        producer.close();
    }
}
