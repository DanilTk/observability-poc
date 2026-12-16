package com.poc.notification.kafka;

import com.poc.notification.event.DemoEvent;
import com.poc.notification.event.NotificationSentEvent;
import com.poc.notification.event.OrderCreatedEvent;
import com.poc.notification.event.Topics;
import com.poc.notification.kafka.CorrelatedPublisher;
import com.poc.notification.domain.Notification;
import com.poc.notification.domain.NotificationRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;

import java.time.Instant;

@Configuration
public class EventListeners {

    private static final Logger log = LoggerFactory.getLogger(EventListeners.class);

    private final NotificationRepository repository;
    private final CorrelatedPublisher publisher;

    public EventListeners(NotificationRepository repository, CorrelatedPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Bean
    NewTopic notificationEvents() {
        return TopicBuilder.name(Topics.NOTIFICATION_EVENTS).partitions(3).replicas(1).build();
    }

    @KafkaListener(topics = Topics.ORDER_EVENTS,
            properties = "json.value.type=com.poc.notification.event.OrderCreatedEvent")
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent orderId={} customer={}", event.orderId(), event.customer());

        Notification n = new Notification();
        n.setOrderId(event.orderId());
        n.setChannel("EMAIL");
        n.setMessage("Order " + event.orderId() + " confirmed for " + event.customer() + " (" + event.item() + ")");
        repository.save(n);
        log.info("Notification {} stored, sending 'sent' event back", n.getId());

        publisher.publish(Topics.NOTIFICATION_EVENTS, String.valueOf(event.orderId()),
                new NotificationSentEvent(event.orderId(), n.getChannel(), n.getMessage(), Instant.now().toString()));
    }

    @KafkaListener(topics = Topics.DEMO_EVENTS,
            properties = "json.value.type=com.poc.notification.event.DemoEvent")
    public void onDemoEvent(DemoEvent event) {
        log.info("Received DemoEvent id={} message={}", event.id(), event.message());

        Notification n = new Notification();
        n.setChannel("DEMO");
        n.setMessage(event.message());
        repository.save(n);
    }
}
