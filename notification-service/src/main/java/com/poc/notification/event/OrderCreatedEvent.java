package com.poc.notification.event;

/** order-service -> notification-service, topic "order-events". */
public record OrderCreatedEvent(Long orderId, String customer, String item, double amount, String createdAt) {
}
