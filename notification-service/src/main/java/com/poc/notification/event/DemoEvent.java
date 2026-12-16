package com.poc.notification.event;

/** Free-form event published through the plain REST endpoint, topic "demo-events". */
public record DemoEvent(String id, String message, String createdAt) {
}
