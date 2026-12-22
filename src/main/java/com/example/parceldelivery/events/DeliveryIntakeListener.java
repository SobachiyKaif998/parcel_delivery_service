package com.example.parceldelivery.events;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lab.kafka.enabled", havingValue = "true")
class DeliveryIntakeListener {
    private final EventStore events;

    DeliveryIntakeListener(EventStore events) { this.events = events; }

    @KafkaListener(topics = ParcelEvent.REGISTRATIONS, groupId = "delivery-intake-v1")
    public void receive(ConsumerRecord<String, String> record) {
        events.accept(ParcelEvent.REGISTERED, record.key(), record.value());
    }
}
