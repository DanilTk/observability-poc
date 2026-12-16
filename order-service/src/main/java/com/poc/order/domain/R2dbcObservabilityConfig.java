package com.poc.order.domain;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.Tags;
import io.micrometer.observation.ObservationRegistry;
import io.r2dbc.pool.ConnectionPool;
import io.r2dbc.pool.PoolMetrics;
import io.r2dbc.proxy.ProxyConnectionFactory;
import io.r2dbc.proxy.core.QueryExecutionInfo;
import io.r2dbc.proxy.listener.ProxyExecutionListener;
import io.r2dbc.proxy.observation.ObservationProxyExecutionListener;
import io.r2dbc.spi.ConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.stream.Collectors;

/**
 * R2DBC has no built-in SQL metrics, so:
 *  - every query is timed through r2dbc-proxy's observation listener  -> r2dbc_query_seconds_*
 *  - slow queries are logged to the SLOW_SQL logger (shows up in Loki)
 *  - pool state is exposed as gauges                                    -> r2dbc_pool_*
 * Query text is deliberately NOT a metric tag (unbounded cardinality); it only goes to the slow-query log.
 */
@Configuration
public class R2dbcObservabilityConfig {

    private static final Logger slowLog = LoggerFactory.getLogger("SLOW_SQL");

    /** Thread / connection-id style tags would grow with the thread count; keep the metric low-cardinality. */
    @Bean
    MeterFilter r2dbcTagFilter() {
        return MeterFilter.ignoreTags("r2dbc.thread", "r2dbc.connection");
    }

    @Bean
    static BeanPostProcessor r2dbcObservabilityPostProcessor(ObjectProvider<ObservationRegistry> observations,
                                                             ObjectProvider<MeterRegistry> meters,
                                                             @Value("${observability.sql.slow-query-threshold-ms:1000}") long slowMs,
                                                             @Value("${spring.r2dbc.url}") String r2dbcUrl) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (!(bean instanceof ConnectionPool pool)) {
                    return bean;
                }
                pool.getMetrics().ifPresent(m -> bindPoolGauges(meters.getObject(), m));

                ProxyExecutionListener slowQueryListener = new ProxyExecutionListener() {
                    @Override
                    public void afterQuery(QueryExecutionInfo info) {
                        long ms = info.getExecuteDuration().toMillis();
                        if (ms >= slowMs) {
                            slowLog.warn("Slow query took {} ms (threshold {} ms): {}", ms, slowMs,
                                    info.getQueries().stream().map(q -> q.getQuery()).collect(Collectors.joining("; ")));
                        }
                    }
                };
                return ProxyConnectionFactory.builder((ConnectionFactory) pool)
                        .listener(new ObservationProxyExecutionListener(observations.getObject(), pool, r2dbcUrl))
                        .listener(slowQueryListener)
                        .build();
            }
        };
    }

    private static void bindPoolGauges(MeterRegistry registry, PoolMetrics m) {
        Tags tags = Tags.of("pool", "r2dbc");
        Gauge.builder("r2dbc.pool.acquired", m, PoolMetrics::acquiredSize).tags(tags).register(registry);
        Gauge.builder("r2dbc.pool.allocated", m, PoolMetrics::allocatedSize).tags(tags).register(registry);
        Gauge.builder("r2dbc.pool.idle", m, PoolMetrics::idleSize).tags(tags).register(registry);
        Gauge.builder("r2dbc.pool.pending", m, PoolMetrics::pendingAcquireSize).tags(tags).register(registry);
        Gauge.builder("r2dbc.pool.max", m, PoolMetrics::getMaxAllocatedSize).tags(tags).register(registry);
    }
}
