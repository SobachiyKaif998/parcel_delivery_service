package com.example.parceldelivery.events;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lab.kafka.enabled", havingValue = "true")
class ParcelNotifications {
    private final EventStore store;

    ParcelNotifications(EventStore store) { this.store = store; }

    @KafkaListener(topics = ParcelEvent.COMPLETIONS, groupId = "parcel-confirmations-v1")
    public void confirm(ConsumerRecord<String, String> record) {
        store.accept(ParcelEvent.DELIVERED, record.key(), record.value());
    }
}
