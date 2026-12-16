package com.poc.notification.event;

/** notification-service -> order-service, topic "notification-events". */
public record NotificationSentEvent(Long orderId, String channel, String message, String sentAt) {
}
