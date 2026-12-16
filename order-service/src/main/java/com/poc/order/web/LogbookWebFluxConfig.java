package com.poc.order.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.zalando.logbook.Logbook;
import org.zalando.logbook.spring.webflux.LogbookWebFilter;

@Configuration
public class LogbookWebFluxConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 10) // after CorrelationIdWebFilter so the id is already in the Reactor context
    public LogbookWebFilter logbookWebFilter(Logbook logbook) {
        return new LogbookWebFilter(logbook);
    }
}
