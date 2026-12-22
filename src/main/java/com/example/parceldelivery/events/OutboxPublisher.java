package com.example.parceldelivery.events;

import java.util.concurrent.TimeUnit;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lab.kafka.enabled", havingValue = "true")
class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final EventStore events;
    private final KafkaTemplate<String, String> kafka;

    OutboxPublisher(EventStore events, KafkaTemplate<String, String> kafka) {
        this.events = events;
        this.kafka = kafka;
    }

    // Runs outside the REST thread and never waits on Kafka while holding a DB transaction.
    @Scheduled(fixedDelay = 500)
    public void publish() {
        for (var item : events.pending()) {
            String topic = ParcelEvent.REGISTERED.equals(item.type())
                    ? ParcelEvent.REGISTRATIONS : ParcelEvent.COMPLETIONS;
            try {
                kafka.send(topic, item.parcelId().toString(), item.json()).get(10, TimeUnit.SECONDS);
                events.acknowledge(item.id());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                log.warn("Will retry publishing {}: {}", item.id(), ex.getMessage());
                return;
            }
        }
    }
}
