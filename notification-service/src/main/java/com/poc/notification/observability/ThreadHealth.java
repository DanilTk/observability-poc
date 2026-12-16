package com.poc.notification.observability;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Deadlock detection as a metric: every 5 s asks the JVM for threads deadlocked on monitors or j.u.c locks
 * (ThreadMXBean.findDeadlockedThreads) and exposes the count as jvm.threads.deadlocked. A newly found deadlock is
 * logged once at ERROR with who waits for what. Cheap: the check runs off the scrape path and on a daemon thread.
 */
@Component
public class ThreadHealth implements MeterBinder {

    private static final Logger log = LoggerFactory.getLogger(ThreadHealth.class);
    private final ThreadMXBean mx = ManagementFactory.getThreadMXBean();
    private final AtomicInteger deadlocked = new AtomicInteger();
    private volatile String lastReported = "";

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("jvm.threads.deadlocked", deadlocked, AtomicInteger::get)
                .description("Threads currently deadlocked (monitors and ownable synchronizers)").register(registry);
        ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "deadlock-detector"); t.setDaemon(true); return t; });
        ex.scheduleWithFixedDelay(this::check, 5, 5, TimeUnit.SECONDS);
    }

    private void check() {
        try {
            long[] ids = mx.findDeadlockedThreads();
            deadlocked.set(ids == null ? 0 : ids.length);
            if (ids == null) { lastReported = ""; return; }
            String key = Arrays.toString(ids);
            if (key.equals(lastReported)) return;
            lastReported = key;
            StringBuilder sb = new StringBuilder("Deadlock detected between " + ids.length + " threads:");
            for (ThreadInfo ti : mx.getThreadInfo(ids, true, true))
                if (ti != null) sb.append("\n  '").append(ti.getThreadName()).append("' waits for ").append(ti.getLockName())
                        .append(" held by '").append(ti.getLockOwnerName()).append("'");
            log.error(sb.toString());
        } catch (Exception e) {
            log.warn("deadlock check failed", e);
        }
    }
}
