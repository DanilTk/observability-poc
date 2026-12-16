package com.poc.notification.observability;

import io.micrometer.core.instrument.FunctionCounter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Metrics;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

/**
 * Exposes the logging pipeline's health:
 *  - logging_async_discarded_total / logging_async_dropped_total / logging_async_queue_size per appender
 *  - the Loki shipper's own metrics (loki4j_*), which register on Micrometer's global registry, so ours is added to it
 */
@Component
public class LogPipelineMetrics implements MeterBinder {

    @Override
    public void bindTo(MeterRegistry registry) {
        Metrics.addRegistry(registry);
        CountingAsyncAppender.registry().forEach((name, stats) -> {
            Tags tags = Tags.of("appender", name);
            FunctionCounter.builder("logging.async.discarded", stats, CountingAsyncAppender.Stats::discarded)
                    .description("Log events shed on purpose because the async queue passed its discarding threshold")
                    .tags(tags).register(registry);
            FunctionCounter.builder("logging.async.dropped", stats, CountingAsyncAppender.Stats::dropped)
                    .description("Log events lost because the async queue was completely full")
                    .tags(tags).register(registry);
            Gauge.builder("logging.async.queue.size", stats, CountingAsyncAppender.Stats::queued).tags(tags).register(registry);
            Gauge.builder("logging.async.queue.capacity", stats, CountingAsyncAppender.Stats::capacity).tags(tags).register(registry);
        });
    }
}
