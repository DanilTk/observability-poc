package com.poc.order.event;

/** order-service -> notification-service, topic "order-events". */
public record OrderCreatedEvent(Long orderId, String customer, String item, double amount, String createdAt) {
}
