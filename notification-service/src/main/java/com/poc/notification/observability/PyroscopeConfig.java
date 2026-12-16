package com.poc.notification.observability;

import io.pyroscope.javaagent.EventType;
import io.pyroscope.javaagent.PyroscopeAgent;
import io.pyroscope.javaagent.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import java.util.Map;

/**
 * Continuous profiling: async-profiler inside the JVM pushes CPU / allocation / lock profiles to Pyroscope
 * (flame graphs in Grafana). Overhead is a few percent; disable with PYROSCOPE_ENABLED=false.
 */
@Configuration
public class PyroscopeConfig {

    @Value("${pyroscope.enabled:true}") boolean enabled;
    @Value("${pyroscope.url:http://localhost:4040}") String url;
    @Value("${spring.application.name}") String appName;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!enabled) return;
        PyroscopeAgent.start(new Config.Builder()
                .setApplicationName(appName)
                .setServerAddress(url)
                .setProfilingEvent(EventType.ITIMER)      // CPU without perf_events (works on macOS/containers)
                .setProfilingAlloc("524288")              // sample an allocation every ~512 KB
                .setProfilingLock("10ms")                 // lock contention longer than 10 ms
                .setLabels(Map.of("env", "poc"))
                .build());
    }
}
