package com.example.parceldelivery.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "lab.kafka.enabled", havingValue = "true")
class KafkaConfiguration {
    @Bean NewTopic registrations() {
        return TopicBuilder.name(ParcelEvent.REGISTRATIONS).partitions(1).replicas(1).build();
    }

    @Bean NewTopic completions() {
        return TopicBuilder.name(ParcelEvent.COMPLETIONS).partitions(1).replicas(1).build();
    }

    @Bean DefaultErrorHandler retryDatabaseErrors() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}
