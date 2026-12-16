package com.poc.notification.kafka;

import com.poc.notification.observability.Correlation;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

/**
 * Publishes events with the current correlation id as a Kafka header. The trace context
 * (traceparent) is added separately by Spring Kafka's observation support.
 */
@Component
public class CorrelatedPublisher {

    private static final Logger log = LoggerFactory.getLogger(CorrelatedPublisher.class);

    private final KafkaTemplate<String, Object> template;

    public CorrelatedPublisher(KafkaTemplate<String, Object> template) {
        this.template = template;
    }

    public CompletableFuture<SendResult<String, Object>> publish(String topic, String key, Object payload) {
        ProducerRecord<String, Object> record = new ProducerRecord<>(topic, key, payload);
        record.headers().add(Correlation.HEADER, Correlation.currentOrNew().getBytes(StandardCharsets.UTF_8));
        log.debug("Publishing {} to topic={} key={}", payload.getClass().getSimpleName(), topic, key);
        return template.send(record);
    }
}
