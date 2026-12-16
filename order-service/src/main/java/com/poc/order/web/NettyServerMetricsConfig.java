package com.poc.order.web;

import org.springframework.boot.reactor.netty.NettyReactiveWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Turns on Reactor Netty server metrics (reactor.netty.http.server.*): open connections, bytes, data/response time. */
@Configuration
public class NettyServerMetricsConfig {

    @Bean
    WebServerFactoryCustomizer<NettyReactiveWebServerFactory> nettyServerMetrics() {
        // uriMapper: collapse every URI into one tag value (cardinality!) - per-URI timing is already in http.server.requests
        return factory -> factory.addServerCustomizers(server -> server.metrics(true, uri -> "all"));
    }
}
