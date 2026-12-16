package com.poc.order.kafka;

import com.poc.order.event.NotificationSentEvent;
import com.poc.order.event.Topics;
import com.poc.order.domain.OrderService;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;

/** Closes the loop: notification-service tells us the customer was notified. */
@Configuration
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final OrderService orders;

    public NotificationListener(OrderService orders) {
        this.orders = orders;
    }

    @Bean
    NewTopic orderEvents() {
        return TopicBuilder.name(Topics.ORDER_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic demoEvents() {
        return TopicBuilder.name(Topics.DEMO_EVENTS).partitions(3).replicas(1).build();
    }

    @KafkaListener(topics = Topics.NOTIFICATION_EVENTS,
            properties = "json.value.type=com.poc.order.event.NotificationSentEvent")
    public void onNotification(NotificationSentEvent event) {
        log.info("Received NotificationSentEvent for order {} via {}", event.orderId(), event.channel());
        // Listener threads are plain blocking threads, so block() is fine here.
        orders.markNotified(event.orderId()).block();
    }
}
