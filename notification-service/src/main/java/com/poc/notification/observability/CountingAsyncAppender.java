package com.poc.notification.observability;

import ch.qos.logback.classic.AsyncAppender;
import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * AsyncAppender that remembers how many events it threw away. With neverBlock=true the application never waits for
 * logging, so a full queue means events are silently lost; this makes that loss visible as a metric
 * (see LogPipelineMetrics, dashboard "Telemetry Health").
 *
 * discarded = shed on purpose because the queue passed the discarding threshold (TRACE/DEBUG/INFO first)
 * dropped   = the queue was completely full when the event arrived. Counted from the remaining capacity just before
 *             the enqueue, so under heavy concurrency it can over-count by a few events.
 */
public class CountingAsyncAppender extends AsyncAppender {

    public static final class Stats {
        final LongAdder discarded = new LongAdder();
        final LongAdder dropped = new LongAdder();
        final CountingAsyncAppender appender;

        Stats(CountingAsyncAppender appender) {
            this.appender = appender;
        }

        public long discarded() {
            return discarded.sum();
        }

        public long dropped() {
            return dropped.sum();
        }

        public int queued() {
            return appender.getNumberOfElementsInQueue();
        }

        public int capacity() {
            return appender.getQueueSize();
        }
    }

    private static final Map<String, Stats> REGISTRY = new ConcurrentHashMap<>();

    public static Map<String, Stats> registry() {
        return REGISTRY;
    }

    private Stats stats;

    @Override
    public void start() {
        stats = new Stats(this);
        REGISTRY.put(getName(), stats);
        super.start();
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (isQueueBelowDiscardingThreshold() && isDiscardable(event)) {
            stats.discarded.increment();
            return;
        }
        super.append(event);
    }

    @Override
    protected void put(ILoggingEvent event) {
        boolean full = getRemainingCapacity() == 0;
        super.put(event);
        if (full) {
            stats.dropped.increment();
        }
    }
}
