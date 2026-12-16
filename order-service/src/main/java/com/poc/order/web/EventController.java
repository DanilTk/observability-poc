package com.poc.order.web;

import com.poc.order.event.DemoEvent;
import com.poc.order.event.Topics;
import com.poc.order.kafka.CorrelatedPublisher;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/** Plain (non-reactive return types) REST controller that publishes Kafka events for notification-service. */
@RestController
@RequestMapping("/api/events")
public class EventController {

    public record PublishRequest(String message) {
    }

    private final CorrelatedPublisher publisher;

    public EventController(CorrelatedPublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping
    public Map<String, String> publish(@RequestBody PublishRequest request) throws ExecutionException, InterruptedException {
        DemoEvent event = new DemoEvent(UUID.randomUUID().toString(), request.message(), Instant.now().toString());
        publisher.publish(Topics.DEMO_EVENTS, event.id(), event).get();
        return Map.of("id", event.id(), "topic", Topics.DEMO_EVENTS);
    }

    /** Fire a bunch of events to get something to look at in the dashboards. */
    @PostMapping("/burst")
    public Map<String, Object> burst(@RequestParam(defaultValue = "50") int count) {
        for (int i = 0; i < count; i++) {
            DemoEvent event = new DemoEvent(UUID.randomUUID().toString(), "burst-" + i, Instant.now().toString());
            publisher.publish(Topics.DEMO_EVENTS, event.id(), event);
        }
        return Map.of("published", count, "topic", Topics.DEMO_EVENTS);
    }
}
